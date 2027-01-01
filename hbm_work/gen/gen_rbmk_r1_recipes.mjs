// R1 RBMK crafting recipes. Placeholders for the old anvil/assembly-machine recipes; stage 6
// will replace them with the faithful processing-chain versions.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const recipes = path.join(root,
    'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');
fs.mkdirSync(recipes, { recursive: true });

const tag = (id) => ({ tag: 'forge:ingots/' + id });
const item = (id) => ({ item: id });

const writeShaped = (id, pattern, key, result, count = 1) => {
    fs.writeFileSync(path.join(recipes, id + '.json'), JSON.stringify({
        type: 'minecraft:crafting_shaped',
        pattern,
        key,
        result: { item: result, count }
    }, null, 2) + '\n');
};

const S = tag('steel');
const G = tag('graphite');
const L = tag('lead');
const B = tag('boron');
const U = tag('uranium');
const U235 = tag('u235');
const GLASS = item('minecraft:glass');
const REDSTONE = item('minecraft:redstone');
const CIRCUIT = item('hbm1201resource:circuit_basic');

writeShaped('rbmk_block_blank', ['SGS', 'GSG', 'SGS'], { S, G },
    'hbm1201machine:rbmk_blank', 4);
writeShaped('rbmk_block_moderator', ['GGG', 'GSG', 'GGG'], { G, S },
    'hbm1201machine:rbmk_moderator', 2);
writeShaped('rbmk_block_reflector', ['SLS', 'LSL', 'SLS'], { S, L },
    'hbm1201machine:rbmk_reflector', 4);
writeShaped('rbmk_block_absorber', ['SBS', 'BSB', 'SBS'], { S, B },
    'hbm1201machine:rbmk_absorber', 4);
writeShaped('rbmk_block_control', ['SBS', 'BRB', 'SBS'], { S, B, R: REDSTONE },
    'hbm1201machine:rbmk_control', 2);
writeShaped('rbmk_block_rod', ['SGS', 'G G', 'SGS'], { S, G: GLASS },
    'hbm1201machine:rbmk_rod', 2);
writeShaped('rbmk_block_console', ['SCS', 'GLG', 'SRS'],
    { S, C: CIRCUIT, G: GLASS, L, R: REDSTONE },
    'hbm1201machine:rbmk_console', 1);
writeShaped('rbmk_block_boiler', ['SGS', 'GCG', 'SGS'],
    { S, G: GLASS, C: tag('copper') },
    'hbm1201machine:rbmk_boiler', 1);
writeShaped('rbmk_block_cooler', ['SGS', 'GPG', 'SGS'],
    { S, G: tag('copper'), P: item('minecraft:packed_ice') },
    'hbm1201machine:rbmk_cooler', 1);
writeShaped('rbmk_block_heater', ['SCS', 'CGC', 'SCS'],
    { S, C: tag('copper'), G: GLASS },
    'hbm1201machine:rbmk_heater', 1);
writeShaped('rbmk_block_control_auto', ['SRS', 'RCR', 'SRS'],
    { S, R: REDSTONE, C: item('hbm1201resource:circuit_basic') },
    'hbm1201machine:rbmk_control_auto', 1);

const fuel = (id, ingredient) => writeShaped(id,
    ['SFS', 'F F', 'SFS'], { S, F: ingredient },
    'hbm1201machine:' + id, 1);

fuel('rbmk_fuel_ueu', U);
fuel('rbmk_fuel_meu', item('hbm1201resource:billet_uranium_fuel'));
fuel('rbmk_fuel_heu235', U235);
fuel('rbmk_fuel_po210be', item('hbm1201resource:billet_po210be'));

writeShaped('rbmk_lid', ['SS', 'SG'],
    { S: tag('steel'), G: GLASS }, 'hbm1201machine:rbmk_lid', 2);
writeShaped('rbmk_lid_glass', ['GG', 'GS'],
    { G: GLASS, S: tag('steel') }, 'hbm1201machine:rbmk_lid_glass', 2);
writeShaped('rbmk_block_storage', ['SCS', 'CGC', 'SCS'],
    { S, C: tag('copper'), G: GLASS }, 'hbm1201machine:rbmk_storage', 1);
writeShaped('rbmk_block_outgasser', ['SCS', 'GLG', 'SCS'],
    { S, C: tag('copper'), G: GLASS, L: tag('lead') },
    'hbm1201machine:rbmk_outgasser', 1);
writeShaped('rbmk_block_gauge', ['SCS', 'CGC', 'SCS'],
    { S, C: CIRCUIT, G: GLASS }, 'hbm1201machine:rbmk_gauge', 1);
writeShaped('rbmk_block_indicator', ['SCS', 'CRC', 'SCS'],
    { S, C: CIRCUIT, R: REDSTONE }, 'hbm1201machine:rbmk_indicator', 1);
writeShaped('rbmk_block_autoloader', ['SCS', 'CGC', 'SPS'],
    { S, C: CIRCUIT, G: GLASS, P: item('minecraft:piston') },
    'hbm1201machine:rbmk_autoloader', 1);

console.log('rbmk r1 recipes: 16');
