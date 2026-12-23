# Reads and controls Spotify through the Windows media controls (SMTC).
# Geeked sends one command per line on stdin; poll, clock and listen request one reply.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
$null = [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime]
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
$asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [type[]]@([Windows.Storage.Streams.IInputStream]))

function Await($operation, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
    if (-not $task.Wait(3000)) { throw 'timeout' }
    $task.Result
}
function B64([string]$value) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($value)) }

$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
$manager = Await ($managerType::RequestAsync()) $managerType

# Spotify's slider in the Windows volume mixer (the media controls have no volume of their own).
try {
Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;

[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class DeviceEnumeratorClass { }

[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IDeviceEnumerator {
    void Unused1();
    void GetDefaultAudioEndpoint(int flow, int role, out IDevice device);
}
[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IDevice {
    void Activate(ref Guid iid, int context, IntPtr args, [MarshalAs(UnmanagedType.IUnknown)] out object result);
}
[Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionManager {
    void Unused1();
    void Unused2();
    void GetSessionEnumerator(out ISessionList list);
}
[Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionList {
    void GetCount(out int count);
    void GetSession(int index, [MarshalAs(UnmanagedType.IUnknown)] out object session);
}
[Guid("BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionControl2 {
    void U1(); void U2(); void U3(); void U4(); void U5(); void U6(); void U7(); void U8(); void U9(); void U10(); void U11();
    void GetProcessId(out uint id);
}
[Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISimpleVolume {
    void SetMasterVolume(float level, ref Guid context);
    void GetMasterVolume(out float level);
}

[ComImport, Guid("C02216F6-8C67-4B5B-9D00-D008E73E0064"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionMeter {
    void GetPeakValue(out float peak);
}

public static class SpotifyVolume {
    // Only keep meters for Spotify render sessions. No input device, system mix or PCM.
    static readonly System.Collections.Generic.List<ISessionMeter> meters =
        new System.Collections.Generic.List<ISessionMeter>();
    public static int Peak() {
        int result = -1;
        foreach (ISessionMeter meter in meters) {
            try {
                float value;
                meter.GetPeakValue(out value);
                result = Math.Max(result, (int)Math.Round(value * 10000));
            } catch (COMException) { }
        }
        return result;
    }
    // set < 0 only reads. Returns 0-100, or -1 when Spotify has no audio session.
    public static int Run(int set) {
        meters.Clear();
        IDeviceEnumerator devices = (IDeviceEnumerator)new DeviceEnumeratorClass();
        IDevice device;
        devices.GetDefaultAudioEndpoint(0, 1, out device);
        Guid iid = typeof(ISessionManager).GUID;
        object manager;
        device.Activate(ref iid, 23, IntPtr.Zero, out manager);
        ISessionList list;
        ((ISessionManager)manager).GetSessionEnumerator(out list);
        int count;
        list.GetCount(out count);
        int result = -1;
        for (int i = 0; i < count; i++) {
            object session;
            list.GetSession(i, out session);
            uint id;
            ((ISessionControl2)session).GetProcessId(out id);
            try {
                using (var app = System.Diagnostics.Process.GetProcessById((int)id)) {
                    if (app.ProcessName != "Spotify") continue;
                }
            } catch (ArgumentException) { continue; }
            var meter = session as ISessionMeter;
            if (meter != null) meters.Add(meter);
            ISimpleVolume volume = (ISimpleVolume)session;
            if (set >= 0) {
                Guid context = Guid.Empty;
                volume.SetMasterVolume(set / 100f, ref context);
            }
            float level;
            volume.GetMasterVolume(out level);
            result = (int)Math.Round(level * 100);
        }
        return result;
    }
}
'@
} catch { }
$lastKey = ''
$artSends = 0
$nextMetadata = 0L
$nextMixer = 0L
$volume = -1
$spotify = $null
$props = $null
$useMeter = $null -ne ("SpotifyVolume" -as [type])

while ($null -ne ($command = [Console]::In.ReadLine())) {
    try {
        $fast = $command -eq 'listen' -or $command -eq 'clock'
        $query = $fast -or $command -eq 'poll'
        $now = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
        $refresh = -not $fast -or $now -ge $nextMetadata
        if ($refresh) {
            $spotify = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -match 'Spotify' } | Select-Object -First 1
            $nextMetadata = $now + 200
        }
        if ($command -like 'VOLUME *') {
            $null = [SpotifyVolume]::Run([int]$command.Substring(7))
            continue
        }
        if (-not $query) {
            if ($spotify) {
                if ($command -eq 'PLAY') { $null = Await ($spotify.TryPlayAsync()) ([bool]) }
                if ($command -eq 'PAUSE') { $null = Await ($spotify.TryPauseAsync()) ([bool]) }
                if ($command -eq 'NEXT') { $null = Await ($spotify.TrySkipNextAsync()) ([bool]) }
                if ($command -eq 'PREVIOUS') { $null = Await ($spotify.TrySkipPreviousAsync()) ([bool]) }
                if ($command -eq 'STOP') {
                    # Spotify has no real stop: pause, then rewind.
                    $null = Await ($spotify.TryPauseAsync()) ([bool])
                    $null = Await ($spotify.TryChangePlaybackPositionAsync(0)) ([bool])
                }
            }
            continue
        }
        if (-not $spotify) { [Console]::Out.WriteLine('NONE'); continue }
        if ($refresh) {
            $props = $null
            $props = Await ($spotify.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
        }
        if (-not $props.Title) { [Console]::Out.WriteLine('NONE'); continue }
        # The thumbnail can lag behind the title, so send it for a few polls after a change.
        $key = "$($props.Title)|$($props.Artist)|$($props.AlbumTitle)"
        if ($key -ne $lastKey) { $lastKey = $key; $artSends = 3 }
        $art = ''
        if (-not $fast -and $artSends -gt 0 -and $props.Thumbnail) {
            $artSends--
            try {
                $stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
                $reader = $asStream.Invoke($null, @($stream))
                $memory = New-Object IO.MemoryStream
                $reader.CopyTo($memory)
                $art = [Convert]::ToBase64String($memory.ToArray())
                $reader.Dispose()
            } catch { }
        }
        # Reading the cached meter is cheap. Only enumerate sessions occasionally.
        if ($useMeter -and $now -ge $nextMixer) {
            $nextMixer = $now + 1500
            try { $volume = [SpotifyVolume]::Run(-1) } catch { $volume = -1 }
        }
        $info = $spotify.GetPlaybackInfo()
        $playing = [string]$info.PlaybackStatus -eq 'Playing'
        $timeline = $spotify.GetTimelineProperties()
        $stamp = [DateTimeOffset]::UtcNow
        $measured = $stamp.ToUnixTimeMilliseconds()
        $position = $timeline.Position.TotalMilliseconds
        $duration = [long]$timeline.EndTime.TotalMilliseconds
        $age = ($stamp - $timeline.LastUpdatedTime).TotalMilliseconds
        if ($playing -and $age -gt 0 -and $age -lt 86400000) {
            $position += $age
        }
        $peak = -1
        if ($command -eq 'listen' -and $playing -and $useMeter) {
            try { $peak = [SpotifyVolume]::Peak() } catch { }
        }
        $fields = @('S', [int]$playing, [long]$position, $duration,
            (B64 $props.Title), (B64 $props.Artist), (B64 $props.AlbumTitle), $art, $volume, $measured, $peak)
        [Console]::Out.WriteLine($fields -join "`t")
    } catch {
        if ($query) { $nextMetadata = 0L; [Console]::Out.WriteLine('NONE') }
    }
}
