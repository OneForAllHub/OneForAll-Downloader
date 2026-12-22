# Generates the desktop app icon (PNG + ICO) with the OFAH brand gradient and download glyph.
param(
    [string]$OutDir = (Join-Path $PSScriptRoot "..\desktopApp\icons")
)
Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = "Stop"

$outFull = [System.IO.Path]::GetFullPath($OutDir)
New-Item -ItemType Directory -Force -Path $outFull | Out-Null

function New-RoundedPath([single]$x, [single]$y, [single]$w, [single]$h, [single]$r) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    $p.AddArc($x, $y, $d, $d, 180, 90)
    $p.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $p.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $p.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $p.CloseFigure()
    return $p
}

$bmp = New-Object System.Drawing.Bitmap(256, 256)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.Clear([System.Drawing.Color]::Transparent)

# Background tile
$tile = New-RoundedPath 10 10 236 236 58
$bg = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.Point(10, 10)),
    (New-Object System.Drawing.Point(246, 246)),
    [System.Drawing.Color]::FromArgb(255, 20, 26, 58),
    [System.Drawing.Color]::FromArgb(255, 11, 14, 26))
$g.FillPath($bg, $tile)

$glowBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.Point(10, 10)),
    (New-Object System.Drawing.Point(246, 246)),
    [System.Drawing.Color]::FromArgb(150, 124, 77, 255),
    [System.Drawing.Color]::FromArgb(150, 236, 72, 153))
$glowPath = New-RoundedPath 10 10 236 236 58
$g.SetClip($glowPath)
$g.FillEllipse((New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(70, 124, 77, 255))), -60, -70, 300, 260)
$g.ResetClip()

# Accent ring
$ringPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(70, 255, 255, 255), 2)
$g.DrawPath($ringPen, (New-RoundedPath 11 11 234 234 57))

# Gradient arrow
$arrowBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.Point(90, 44)),
    (New-Object System.Drawing.Point(170, 180)),
    [System.Drawing.Color]::FromArgb(255, 159, 122, 255),
    [System.Drawing.Color]::FromArgb(255, 255, 77, 141))
$arrowBrush.InterpolationColors = (New-Object System.Drawing.Drawing2D.ColorBlend(3) -Property @{
    Colors = [System.Drawing.Color[]]@(
        [System.Drawing.Color]::FromArgb(255, 159, 122, 255),
        [System.Drawing.Color]::FromArgb(255, 255, 77, 141),
        [System.Drawing.Color]::FromArgb(255, 255, 166, 61))
    Positions = [single[]]@(0.0, 0.55, 1.0)
})

# Shaft
$g.FillPath($arrowBrush, (New-RoundedPath 112 48 32 74 12))
# Arrow head
$head = New-Object System.Drawing.Drawing2D.GraphicsPath
$head.AddPolygon(@(
    (New-Object System.Drawing.Point(74, 112)),
    (New-Object System.Drawing.Point(182, 112)),
    (New-Object System.Drawing.Point(128, 180))
))
$g.FillPath($arrowBrush, $head)

# Tray (U shape)
$trayPath = New-Object System.Drawing.Drawing2D.GraphicsPath
$trayPath.AddLines(@(
    (New-Object System.Drawing.Point(62, 174)),
    (New-Object System.Drawing.Point(62, 190)),
    (New-Object System.Drawing.Point(72, 204)),
    (New-Object System.Drawing.Point(84, 210)),
    (New-Object System.Drawing.Point(172, 210)),
    (New-Object System.Drawing.Point(184, 204)),
    (New-Object System.Drawing.Point(194, 190)),
    (New-Object System.Drawing.Point(194, 174)),
    (New-Object System.Drawing.Point(172, 174)),
    (New-Object System.Drawing.Point(172, 186)),
    (New-Object System.Drawing.Point(84, 186)),
    (New-Object System.Drawing.Point(84, 174))
))
$trayPath.CloseFigure()
$trayBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(245, 244, 241, 255))
$g.FillPath($trayBrush, $trayPath)

$g.Dispose()
$pngPath = Join-Path $outFull "icon.png"
$bmp.Save($pngPath, [System.Drawing.Imaging.ImageFormat]::Png)

# ICO with embedded PNG (256x256)
$pngBytes = [System.IO.File]::ReadAllBytes($pngPath)
$icoPath = Join-Path $outFull "icon.ico"
$fs = [System.IO.File]::Create($icoPath)
$bw = New-Object System.IO.BinaryWriter($fs)
$bw.Write([UInt16]0)      # reserved
$bw.Write([UInt16]1)      # type: icon
$bw.Write([UInt16]1)      # count
$bw.Write([Byte]0)        # width 256
$bw.Write([Byte]0)        # height 256
$bw.Write([Byte]0)        # palette
$bw.Write([Byte]0)        # reserved
$bw.Write([UInt16]1)      # planes
$bw.Write([UInt16]32)     # bit count
$bw.Write([UInt32]$pngBytes.Length)
$bw.Write([UInt32]22)     # offset
$bw.Write($pngBytes)
$bw.Close()
$bmp.Dispose()
Write-Host "Icon written: $pngPath ($($pngBytes.Length) bytes), $icoPath"
