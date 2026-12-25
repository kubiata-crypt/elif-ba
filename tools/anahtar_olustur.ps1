# Elif Ba imza anahtarını oluşturur. Program kurmaz, internete bağlanmaz.
# Çalıştırmak için: dosyaya sağ tıklayın, "PowerShell ile çalıştır" seçin.
param([string]$Klasor = (Join-Path ([Environment]::GetFolderPath('Desktop')) 'elif-ba-anahtar'), [switch]$Sessiz)
$ErrorActionPreference = 'Stop'
$yeniKlasor = $false

function Bitir([string]$Mesaj, [int]$Kod) {
    Write-Host ''
    Write-Host $Mesaj
    if (-not $Sessiz) { Read-Host 'Kapatmak için Enter tuşuna basın' | Out-Null }
    exit $Kod
}

try {
    # Var olan anahtarın üzerine asla yazılmaz: kaybolursa uygulama güncellenemez.
    if (Test-Path $Klasor) { Bitir "Bu klasör zaten var, hiçbir şey değiştirilmedi: $Klasor" 1 }

    $harfler = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789'
    $rastgele = [Security.Cryptography.RandomNumberGenerator]::Create()
    $bayt = New-Object byte[] 1
    $sifre = ''
    while ($sifre.Length -lt 32) {
        $rastgele.GetBytes($bayt)
        # Her harf eşit olasılıkla seçilsin diye fazlası atılır.
        if ($bayt[0] -lt $harfler.Length * 4) { $sifre += $harfler[$bayt[0] % $harfler.Length] }
    }

    # Bu ad APK içinde herkese görünür; kişisel bilgi yazılmaz.
    $sertifika = New-SelfSignedCertificate -Type Custom -Subject 'CN=Elif Ba' -FriendlyName 'elif-ba' `
        -KeyAlgorithm RSA -KeyLength 4096 -HashAlgorithm SHA256 -KeyExportPolicy Exportable `
        -NotAfter (Get-Date).AddYears(40) -CertStoreLocation 'Cert:\CurrentUser\My'

    New-Item -ItemType Directory -Path $Klasor | Out-Null
    $yeniKlasor = $true
    $dosya = Join-Path $Klasor 'elif-ba.pfx'
    try {
        $guvenli = ConvertTo-SecureString $sifre -AsPlainText -Force
        Export-PfxCertificate -Cert $sertifika -FilePath $dosya -Password $guvenli | Out-Null
    } finally {
        # Anahtar yalnızca klasörde kalsın.
        Remove-Item "Cert:\CurrentUser\My\$($sertifika.Thumbprint)" -DeleteKey
    }
    [IO.File]::WriteAllText((Join-Path $Klasor '1-ELIFBA_ANAHTAR.txt'), [Convert]::ToBase64String([IO.File]::ReadAllBytes($dosya)))
    [IO.File]::WriteAllText((Join-Path $Klasor '2-ELIFBA_SIFRE.txt'), $sifre)
} catch {
    # Yarım kalan klasör yeni denemeyi engellemesin.
    if ($yeniKlasor) { Remove-Item $Klasor -Recurse }
    Bitir "Olmadı: $($_.Exception.Message)" 1
}

if (-not $Sessiz) { Invoke-Item $Klasor }
Bitir "Hazır: $Klasor`nBu klasörü şimdi bir USB belleğe de kopyalayın. Kimseyle paylaşmayın." 0
