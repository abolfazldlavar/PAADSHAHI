# پادشاهی (Padeshahi)

بازی استراتژیک هم‌زمان قرون‌وسطایی با گرافیک **۲D Isometric Pixel Art** برای اندروید، الهام‌گرفته از فضای **جنگ‌های صلیبی (Stronghold Crusader)**.

## دریافت خروجی APK از گیت‌هاب
این پروژه مجهز به فایل خودکار **GitHub Actions** (در مسیر `.github/workflows/build-apk.yml`) است:

1. پروژه را به مخزن **GitHub** خود Push کنید.
2. وارد تب **Actions** در صفحه مخزن شوید.
3. Workflow با نام **Build Android APK** به‌صورت خودکار اجرا می‌شود (همچنین می‌توانید با دکمه **Run workflow** آن را دستی اجرا کنید).
4. پس از سبز شدن بیلد، وارد اجرای آن شوید و از بخش **Artifacts** فایل **`Padeshahi-Debug-APK`** را دانلود کنید.
5. فایل زیپ را باز کرده و **`app-debug.apk`** را روی گوشی اندرویدی خود نصب کنید.

## ساخت دستی با ترمینال
```bash
chmod +x gradlew
./gradlew assembleDebug
```
خروجی در مسیر زیر ساخته می‌شود:
`app/build/outputs/apk/debug/app-debug.apk`

## ویژگی‌ها
- نقشه بزرگ **۷۲×۷۲** (۹×۹ چانک) با رودخانه، ۵ پل سنگی، جنگل، رگه‌های سنگ و آهن، روستاهای بی‌طرف و دژ دشمن
- ۱۹ نوع ساختمان دسته‌بندی‌شده در ۴ تب (دفاع، نظامی، غذا، اقتصاد) با تصویر پیکسل‌آرت اختصاصی
- زنجیره تولید گندم ← آسیاب ← نانوایی، مالیات، رضایت عمومی و بازار تجارت کاروانی
- ۶ واحد رزمی با مسیریابی A*، دکمه **انتخاب همه** و **لغو انتخاب**
- مه جنگ، چرخه شب و روز، مأموریت‌ها، فناوری‌ها و ذخیره چنداسلاتی

## کلیدها، امضای Release و تنظیمات GitHub Secrets
برای انتشار رسمی در **کافه‌بازار** و **مایکت**، فایل کلید خصوصی و رمزها هرگز نباید در Git ذخیره شوند.

### GitHub Repository Secrets
| نام Secret | ضروری؟ | توضیح |
|---|---|---|
| `RELEASE_KEYSTORE_BASE64` | بله (Release) | خروجی `base64 -w 0 my-upload-key.jks` با `alias=upload` |
| `RELEASE_STORE_PASSWORD` | بله (Release) | رمز فایل Keystore انتشار |
| `RELEASE_KEY_PASSWORD` | بله (Release) | رمز کلید خصوصی با نام مستعار `upload` |
| `BAZAAR_RSA_PUBLIC_KEY` | اختیاری (در Debug) / ضروری برای پرداخت واقعی کافه‌بازار | کلید عمومی RSA دریافت‌شده از پنل توسعه‌دهندگان کافه‌بازار |
| `MYKET_RSA_PUBLIC_KEY` | اختیاری (در Debug) / ضروری برای پرداخت واقعی مایکت | کلید عمومی RSA دریافت‌شده از پنل توسعه‌دهندگان مایکت |

### GitHub Repository Variables
| نام Variable | مقدار پیش‌فرض | توضیح |
|---|---|---|
| `REQUIRE_STORE_KEYS` | `false` | اگر `true` باشد، در نبود `BAZAAR_RSA_PUBLIC_KEY` یا `MYKET_RSA_PUBLIC_KEY` بیلد Release متوقف می‌شود |

### ساخت کلید انتشار دائمی روی سیستم شخصی
```bash
keytool -genkeypair -storetype PKCS12 -keystore my-upload-key.jks \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=PAADSHAHI Release, O=PAADSHAHI, C=IR"
base64 -w 0 my-upload-key.jks > keystore.b64
```
سپس محتوای `keystore.b64` را در `RELEASE_KEYSTORE_BASE64` قرار دهید، فایل `keystore.b64` را پاک کنید و از `my-upload-key.jks` و رمزهای آن نسخه پشتیبان آفلاین بگیرید.



## Audio asset size optimization

The source audio remains lossless PCM WAV in the repository. Before Debug and Release CI builds,
`scripts/compress-audio-assets.sh` converts the WAV files in `app/src/main/res/raw/` to
stereo 44.1 kHz Ogg Vorbis (quality 4), then removes the WAV copies from that temporary build
workspace. The resource basenames stay unchanged, so existing `R.raw.*` references continue
to work with Android's Ogg decoder. For a local optimized build, install FFmpeg and run:

```bash
bash scripts/compress-audio-assets.sh
./gradlew :app:assembleDebug
```

The conversion is lossy; keep the original WAV files in version control as the source masters.
