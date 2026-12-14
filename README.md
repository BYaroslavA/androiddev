# Блокувальник Галереї

Android-застосунок із фоновим сервісом (**Foreground Service**), який не дозволяє запускати програму «Галерея» на пристрої. Коли користувач відкриває Галерею, сервіс миттєво перехоплює запуск і показує екран блокування.

---

## Скріншоти

> Додайте зображення у папку `docs/`, щоб вони відображалися нижче:

<img width="258" height="629" alt="image" src="https://github.com/user-attachments/assets/e0a08f2a-02d0-4309-ac1f-9de4654513fc" />


<img width="265" height="751" alt="image" src="https://github.com/user-attachments/assets/27219b2a-b1a2-4060-b814-038b176bf39a" />


---

## Як це працює

1. Користувач надає системні дозволи:
   - **Доступ до статистики використання (`Usage Access`)** — дозволяє сервісу визначати, яка програма зараз відкрита на екрані.
   - **Відображення поверх інших вікон (`Overlay`)** — дозволяє фоновому сервісу миттєво перекривати сторонній застосунок на Android 10–17.
   - **Сповіщення (`POST_NOTIFICATIONS`)** *(опціонально)* — відображає статус сервісу та кнопку «Зупинити» у шторці сповіщень.
2. Після натискання **«Запустити»** стартує [`GalleryBlockerService`](app/src/main/java/com/example/myapplication/service/GalleryBlockerService.kt) як Foreground Service (`specialUse`).
3. Сервіс кожні `350 мс` перевіряє активний застосунок через `UsageStatsManager`.
4. Щойно на передньому плані з'являється будь-який застосунок Галереї, сервіс:
   - фіксує спробу в лічильнику та оновлює сповіщення;
   - показує `Toast` із попередженням;
   - запускає [`BlockedActivity`](app/src/main/java/com/example/myapplication/BlockedActivity.kt), яка перекриває Галерею (кнопка «Назад» веде на головний екран, а не назад у Галерею).

---

## Цільові пакети Галереї

[`GalleryPackages`](app/src/main/java/com/example/myapplication/service/GalleryPackages.kt) автоматично знаходить програми з категорії `Intent.CATEGORY_APP_GALLERY` та перевіряє стандартні пакети:
- `com.google.android.apps.photos` (Google Photos)
- `com.google.android.apps.photosgo` (Gallery Go)
- `com.android.gallery3d` / `com.android.gallery` (AOSP Gallery)
- `com.sec.android.gallery3d` (Samsung Gallery)
- `com.miui.gallery` (Xiaomi / MIUI Gallery)
- `com.coloros.gallery3d` / `com.oplus.gallery3d` / `com.oneplus.gallery`
- `com.huawei.photos`, `com.vivo.gallery`, `org.fossify.gallery` та інші

---

## Стек технологій

- **Мова**: Kotlin (AGP `9.5.3` built-in Kotlin)
- **UI**: Jetpack Compose, Material 3, Edge-to-Edge
- **Фонова робота**: Android `Service` (`FOREGROUND_SERVICE_TYPE_SPECIAL_USE`), `UsageStatsManager`, `Handler` + `Looper`
- **Реактивний стан**: `StateFlow` + `collectAsStateWithLifecycle`
- **SDK**: `minSdk = 33`, `compileSdk = 37`, `targetSdk = 37`

---

## Основні файли

```text
app/src/main/
├── AndroidManifest.xml                                  # Дозволи, <queries>, сервіс і BlockedActivity
└── java/com/example/myapplication/
    ├── MainActivity.kt                                  # Екран керування сервісом і дозволами
    ├── BlockedActivity.kt                               # Екран блокування запуску Галереї
    └── service/
        ├── GalleryBlockerService.kt                     # Foreground Service моніторингу та блокування
        └── GalleryPackages.kt                           # Визначення встановлених програм Галереї
```

---

## Збірка

```bash
./gradlew :app:assembleDebug
```
