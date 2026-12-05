# GitHub Üzerinden Otomatik `.apk` Alma Rehberi

Bu proje GitHub'a yüklendiği anda **GitHub Actions** otomatik olarak çalışır ve kurulum gerektirmeden doğrudan telefonunuza indirebileceğiniz **`SahinVIPTransfer-debug.apk`** dosyasını üretir.

---

## 1. Yeni Bir GitHub Deposu (Repository) Açın
1. GitHub'da sağ üstteki **`+`** → **`New repository`** butonuna tıklayın.
2. Repo adına örneğin **`sahin-vip-transfer`** yazın ve **`Create repository`** deyin.

---

## 2. Dosyaları GitHub'a Yükleyin (2 Yöntemden Birini Seçin)

### Yöntem A: Terminal / Git ile Tek Seferde Gönderme (Önerilen - Gizli `.github` klasörünü de eksiksiz gönderir)
`c:\projelerim\SahinTaksi` klasöründe PowerShell / Terminal açıp sırasıyla çalıştırın:

```powershell
git init
git branch -M main
git add .
git commit -m "Sahin VIP Transfer Android uygulamasi ve otomatik APK workflow"
git remote add origin https://github.com/seri67324-stack/REPO_ADINIZ.git
git push -u origin main
```
*(Not: `REPO_ADINIZ` kısmına açtığınız yeni reponun adını yazın.)*

### Yöntem B: Tarayıcıdan Sürükle-Bırak (`Add file -> Upload files`) ile Gönderirseniz Dikkat!
Windows Gezgini'nden sürükle-bırak yaparken şu klasör ve dosyaları seçin:
- `.github` *(Önemli: GitHub'ın otomatik APK üretmesi bu klasördeki `workflows/build-apk.yml` sayesinde çalışır)*
- `app` *(İçindeki `build` klasörü hariç)*
- `gradle`
- `build.gradle.kts`
- `settings.gradle.kts`
- `gradle.properties`
- `gradlew` ve `gradlew.bat`
- `.gitignore`

> **Kesinlikle Yüklemeyin:** `.gradle`, `.kotlin`, `.idea`, `local.properties` ve `build` klasörlerini sürüklemeyin (bunlar bilgisayarınıza özel önbellek dosyalarıdır).

---

## 3. GitHub'dan `.apk` Dosyasını İndirme
Dosyaları yükledikten sonra ~2-3 dakika içinde derleme biter ve APK'yı **iki yerden** indirebilirsiniz:

1. **Sağ Taraftaki `Releases` Bölümünden (Doğrudan Tek Tık `.apk`):**
   - Repo ana sayfasında sağ taraftaki **Releases** başlığı altında **"Şahin VIP Transfer - Güncel Android APK"** görünür.
   - Tıklayıp doğrudan **`SahinVIPTransfer-debug.apk`** dosyasını telefonunuza indirebilirsiniz (`.zip` açmanıza bile gerek kalmaz).
2. **Üstteki `Actions` Sekmesinden:**
   - Üst menüden **Actions** → en üstteki yeşil tikli **Android APK Derle** çalışmasına tıklayın → en alttaki **Artifacts** kısmından **`SahinVIPTransfer-APK`** paketini indirebilirsiniz.
