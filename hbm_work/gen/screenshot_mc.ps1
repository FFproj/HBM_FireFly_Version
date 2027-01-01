Add-Type @"
using System;
using System.Runtime.InteropServices;
public class Win32Shot {
  [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
  [DllImport("user32.dll")] public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);
}
"@
$p = Get-Process | Where-Object { $_.MainWindowTitle -like '*Minecraft*' } | Select-Object -First 1
if ($null -eq $p) { exit 1 }
[Win32Shot]::SetForegroundWindow($p.MainWindowHandle) | Out-Null
Start-Sleep -Milliseconds 800
[Win32Shot]::keybd_event(0x71, 0, 0, [UIntPtr]::Zero)
Start-Sleep -Milliseconds 120
[Win32Shot]::keybd_event(0x71, 0, 2, [UIntPtr]::Zero)
Start-Sleep -Milliseconds 800
exit 0
