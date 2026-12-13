# حذف فایل‌های قدیمی که در پروژه‌ی فعلی نیستند (مثل PlateRecognizer.kt)
# اجرا: PowerShell را در پوشه‌ی plakyab (کنار فولدر app) باز کن و بزن:  .\clean_stale.ps1
$src = "app\src\main\java\com\golshan\plakyab"
$keep = @(
    "AppInfo.kt",
    "MainActivity.kt",
    "MainViewModel.kt",
    "alpr\AlprEngine.kt",
    "alpr\ImageOps.kt",
    "alpr\PlateEngine.kt",
    "data\CityCodes.kt",
    "data\CityResolver.kt",
    "data\Detection.kt",
    "data\HistoryStore.kt",
    "data\JalaliDate.kt",
    "data\PlateCheck.kt",
    "data\PlateType.kt",
    "data\SettingsStore.kt",
    "export\FileExporter.kt",
    "ocr\FrameCropper.kt",
    "ocr\PlateParser.kt",
    "ui\NavIcons.kt",
    "ui\PlakyabApp.kt",
    "ui\screens\AboutScreen.kt",
    "ui\screens\CameraScreen.kt",
    "ui\screens\Components.kt",
    "ui\screens\HistoryScreen.kt",
    "ui\screens\IranMap.kt",
    "ui\screens\IranMapData.kt",
    "ui\screens\ManualSearchScreen.kt",
    "ui\screens\PlateView.kt",
    "ui\screens\ReverseSearch.kt",
    "ui\screens\SettingsScreen.kt",
    "ui\theme\Theme.kt",
    "ui\theme\Type.kt"
)
Get-ChildItem -Path $src -Recurse -Filter *.kt | ForEach-Object {
    $rel = $_.FullName.Substring((Resolve-Path $src).Path.Length + 1)
    if ($keep -notcontains $rel) { Write-Host "حذف شد: $rel"; Remove-Item $_.FullName }
}
Get-ChildItem -Path "app\src\main\assets" -Filter *.tflite -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "حذف شد: $($_.Name)"; Remove-Item $_.FullName }
Write-Host "تمام شد. حالا Build > Clean Project و دوباره Build."
