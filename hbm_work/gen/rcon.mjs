#!/usr/bin/env node
// Minimal Source RCON client (no dependencies).
// Usage: node rcon.mjs <host> <port> <password> <command...>
import net from 'node:net';

const [host, portArg, password, ...rest] = process.argv.slice(2);
const command = rest.join(' ');
if (!host || !portArg || !password || !command) {
  console.error('usage: rcon.mjs <host> <port> <password> <command...>');
  process.exit(2);
}
const port = Number(portArg);

function packet(id, type, body) {
  const data = Buffer.from(body, 'utf8');
  const buf = Buffer.alloc(14 + data.length);
  buf.writeInt32LE(10 + data.length, 0); // size = id + type + body + 2 nulls
  buf.writeInt32LE(id, 4);
  buf.writeInt32LE(type, 8);
  data.copy(buf, 12);
  buf.writeInt16LE(0, 12 + data.length);
  return buf;
}

function readPackets(socket) {
  return new Promise((resolve, reject) => {
    let buffer = Buffer.alloc(0);
    const onData = (chunk) => {
      buffer = Buffer.concat([buffer, chunk]);
      while (buffer.length >= 4) {
        const size = buffer.readInt32LE(0);
        if (buffer.length < 4 + size) return;
        const body = buffer.subarray(4, 4 + size);
        const id = body.readInt32LE(0);
        const type = body.readInt32LE(4);
        const text = body.subarray(8, body.length - 2).toString('utf8');
        buffer = buffer.subarray(4 + size);
        socket.off('data', onData);
        resolve({ id, type, text });
        return;
      }
    };
    socket.on('data', onData);
    socket.once('error', reject);
  });
}

const socket = net.connect({ host, port });
socket.once('error', (err) => {
  console.error(`[rcon] connect failed: ${err.message}`);
  process.exit(1);
});

socket.once('connect', async () => {
  try {
    socket.write(packet(1, 3, password));
    const auth = await readPackets(socket);
    if (auth.id === -1) {
      console.error('[rcon] authentication failed');
      socket.end();
      process.exit(1);
    }
    socket.write(packet(2, 2, command));
    const reply = await readPackets(socket);
    if (reply.text) console.log(reply.text);
    socket.end();
    process.exit(0);
  } catch (err) {
    console.error(`[rcon] ${err.message}`);
    socket.end();
    process.exit(1);
  }
});
