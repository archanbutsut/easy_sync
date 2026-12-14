
$ErrorActionPreference = "Stop"

$Root = "D:\desktop\App Project\EZSYNC"
$ImagePath = Join-Path $Root "app\src\main\res\drawable\EZSYNC2.png"
$ResPath = Join-Path $Root "app\src\main\res"
$Manifest = Join-Path $Root "app\src\main\AndroidManifest.xml"

if (!(Test-Path $ImagePath)) {
    throw "ไม่พบไฟล์ EZSYNC2.png: $ImagePath"
}

if (!(Test-Path $Manifest)) {
    throw "ไม่พบ AndroidManifest.xml"
}

Add-Type -AssemblyName System.Drawing

# Android launcher icon sizes
$Sizes = @{
    "mipmap-mdpi"    = 48
    "mipmap-hdpi"    = 72
    "mipmap-xhdpi"   = 96
    "mipmap-xxhdpi"  = 144
    "mipmap-xxxhdpi" = 192
}

$Source = [System.Drawing.Image]::FromFile($ImagePath)

try {
    foreach ($Entry in $Sizes.GetEnumerator()) {
        $Folder = Join-Path $ResPath $Entry.Key
        New-Item -ItemType Directory -Force -Path $Folder | Out-Null

        $Size = [int]$Entry.Value
        $Bitmap = New-Object System.Drawing.Bitmap($Size, $Size)
        $Graphics = [System.Drawing.Graphics]::FromImage($Bitmap)

        try {
            $Graphics.Clear([System.Drawing.Color]::Transparent)
            $Graphics.InterpolationMode = "HighQualityBicubic"
            $Graphics.SmoothingMode = "HighQuality"
            $Graphics.PixelOffsetMode = "HighQuality"

            # Fit image without distorting its proportions
            $Scale = [Math]::Min(
                $Size / $Source.Width,
                $Size / $Source.Height
            )

            $Width = [int]($Source.Width * $Scale)
            $Height = [int]($Source.Height * $Scale)
            $X = [int](($Size - $Width) / 2)
            $Y = [int](($Size - $Height) / 2)

            $Graphics.DrawImage($Source, $X, $Y, $Width, $Height)

            $Output = Join-Path $Folder "ic_launcher.png"
            $Bitmap.Save($Output, [System.Drawing.Imaging.ImageFormat]::Png)

            Write-Host "Created: $Output"
        }
        finally {
            $Graphics.Dispose()
            $Bitmap.Dispose()
        }
    }
}
finally {
    $Source.Dispose()
}

# Update AndroidManifest.xml
[xml]$Xml = Get-Content -LiteralPath $Manifest -Raw

$AndroidNs = "http://schemas.android.com/apk/res/android"
$Application = $Xml.SelectSingleNode("/manifest/application")

if ($null -eq $Application) {
    throw "ไม่พบ application element ใน AndroidManifest.xml"
}

$Application.SetAttribute("icon", $AndroidNs, "@mipmap/ic_launcher")
$Application.SetAttribute("roundIcon", $AndroidNs, "@mipmap/ic_launcher")

$Xml.Save($Manifest)

Write-Host ""
Write-Host "EZSYNC ICON UPDATED" -ForegroundColor Green

# Build APK
Set-Location $Root
& .\gradlew.bat :app:assembleDebug

if ($LASTEXITCODE -ne 0) {
    throw "APK BUILD FAILED"
}

Write-Host ""
Write-Host "BUILD SUCCESS!" -ForegroundColor Green
Write-Host "APK: $Root\app\build\outputs\apk\debug\app-debug.apk"
