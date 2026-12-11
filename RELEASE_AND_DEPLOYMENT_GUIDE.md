# AL RED LINE — دليل الاختبار والتشغيل والنشر (Production Release & Deployment Guide)

دليل التشغيل والاختبار الشامل والنشر الرسمي لمنصة **AL RED LINE** على نظام Android (Kotlin + Jetpack Compose + Material 3 + Firebase Firestore + Jetpack Credential Manager).

---

## 1. ملخص البنية التقنية والمراحل المكتملة

| المرحلة | النطاق المنفّذ والمُختبر |
|---|---|
| **المرحلة 1** | واجهات التطبيق الكاملة (10 شاشات)، سمة **Orbital Gold & Deep Obsidian**، دعم فوري للعربية (RTL) والإنجليزية (LTR)، وأيقونة تشغيل مخصصة وخطوط محلية مدمجة (`Cairo`, `Titillium Web`, `PT Sans`, `Spline Sans Mono`). |
| **المرحلة 2** | محرك التصنيف الزمكاني (`SpatialEngine` + `TemporalEngine` + `SpatiotemporalClassificationEngine`)، قاعدة بيانات **Firebase Firestore** السحابية، تسجيل الدخول عبر **Google Sign-In (Credential Manager)**، وقواعد أمان Zero-Trust. |
| **المرحلة 3** | محرك التصنيفات العالمي (`CriteriaEvaluationEngine`, `AntiManipulationGuard`, `RankingHistoryLedger`, `GlobalRankingsEngine`) مع معايير موزونة وعزل السجلات المشبوهة. |
| **المرحلة 4** | نظام الهوية الموحدة والملفات المستقلة (`EntityTypeRegistry`, `EntityIdentityRegistry`, `EntityRelationshipGraph`, `EntityAchievementLedger`) بقوالب متخصصة ودعم أنواع كيانات قابلة للتوسع دون تعديل هيكلي. |
| **المرحلة 5** | نظام الإنجازات المستقل (10 حقول)، بوابة التوثيق ذات المستويات الخمسة، الأرقام القياسية التاريخية بحالاتها الخمس، والألقاب الموثقة بالأدلة فقط. |
| **المرحلة 6** | نظام المستخدمين والحسابات والأدوار الثمانية (`UserAccountGovernanceEngine`)، تجزئة كلمات المرور بـ `PBKDF2-HMAC-SHA256` مع ملح عشوائي، طلبات إثبات الملكية، ومنتقي الصور الآمن دون أذونات تخزين واسعة. |
| **المرحلة 8** | محرك البحث العالمي ثنائي اللغة (`GlobalSearchEngine`) مع تحليل استعلامات التصنيف الطبيعية، الفلاتر السبعة، والاقتراحات التلقائية الفورية مع تحمل الأخطاء الإملائية. |
| **المرحلة 10** | منظومة الجودة والإطلاق (`ReleaseQualityAssuranceEngine`، `DocumentSafetyValidator`، لوحة فحص الإطلاق الحية بالإدارة، اختبارات Robolectric للهاتف والتابلت/الكمبيوتر، واختبارات محاكي Firestore). |

---

## 2. متطلبات التشغيل المحلي

- **JDK 17+** و **Android SDK (compileSdk 36 / targetSdk 36 / minSdk 26)**.
- **Gradle** مثبت في بيئة التطوير (استخدم `gradle` مباشرة أو Android Studio).
- **Node.js 20+** و **Firebase CLI** لتشغيل اختبارات قواعد أمان Firestore محلياً.
- **إعدادات Firebase**:
  - معرف التطبيق: `com.aistudio.alredline.qxvzkm`
  - ملف التهيئة: `app/google-services.json` و `app/src/main/res/values/firebase_applet_config.xml`
  - قاعدة البيانات المسمّاة (Named Database): يتم تحميلها تلقائياً عبر `R.string.firestore_database_id` (ولا يُستخدم المعرف الافتراضي `(default)` إطلاقاً).

---

## 3. تشغيل حزمة الاختبارات الشاملة

### أ. اختبارات الوحدة والتصنيف والملفات والأمان والأداء والواجهات المتجاوبة (JVM + Robolectric)

```bash
gradle :app:testDebugUnitTest
```

تشمل هذه الحزمة تلقائياً:
- `SpatiotemporalEngineTest` — التصنيف المكاني والزماني متعدد المستويات.
- `GlobalRankingsEngineTest` — التقييم الموزون ومنع التلاعب وسجل تاريخ الترتيب.
- `EntityIdentitySystemTest` — الهوية الموحدة والأنواع القابلة للتوسع والعلاقات.
- `AchievementsRecognitionTest` — الإنجازات الـ10 وبوابة التوثيق الخماسية والأرقام القياسية والألقاب.
- `UserAccountGovernanceTest` — الأدوار الثمانية وتجزئة `PBKDF2` وفصل المهام ومنع التوثيق الذاتي.
- `GlobalSearchEngineTest` — الاستعلامات الطبيعية الأربعة والبحث الضبابي والفلاتر السبعة.
- `Phase10ComprehensiveQaTest` — الاختبارات الستة للتصنيف + الستة للملفات + الستة للأمان + اختبارات التحمّل لـ **5,000 كيان و500 عملية متزامنة**.
- `Phase10AdaptiveUiRobolectricTest` — اختبار فعلي لواجهات **الهاتف (`390x844dp`)** و**التابلت/الكمبيوتر (`1280x800dp`)** وتبديل العربية/الإنجليزية ولوحة الجودة الحية.

### ب. اختبارات قواعد أمان قاعدة البيانات (Firestore Security Rules Emulator)

1. شغّل محاكي Firestore على المنفذ `8085`:
   ```bash
   firebase emulators:start --only firestore --project gen-lang-client-0448585767
   ```
2. نفّذ حزمة اختبارات الأمان وعزل المستخدمين:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```

---

## 4. البناء والنشر للإنتاج (Production Build & Release)

### أ. بناء نسخة الاختبار (Debug APK)
```bash
gradle :app:assembleDebug
```

### ب. بناء نسخة الإنتاج (Release APK / Android App Bundle AAB)
```bash
# حزمة متجر Google Play (AAB)
gradle :app:bundleRelease

# ملف تثبيت مباشر (APK)
gradle :app:assembleRelease
```
تُصدَّر الحزم الجاهزة إلى:
- `app/build/outputs/bundle/release/app-release.aab`
- `app/build/outputs/apk/release/app-release.apk`

### ج. نشر قواعد أمان Firestore
```bash
firebase deploy --only firestore:rules
```

---

## 5. قائمة التحقق النهائية قبل النشر (8-Point Delivery Gate)

1. **معالجة الأخطاء الحرجة**: التحقق من `gradle :app:testDebugUnitTest` و`gradle :app:assembleDebug` بنسبة نجاح 100%.
2. **اختبار جميع الوظائف**: اجتياز جميع اختبارات التصنيف الـ6 واختبارات الملفات الـ6 واختبارات البحث الـ5.
3. **اختبار الهاتف والكمبيوتر/التابلت**: اجتياز اختبارات Robolectric لأبعاد الهاتف (`BottomBar`) وأبعاد التابلت/الكمبيوتر (`NavigationRail`).
4. **مراجعة تجربة المستخدم**: التحقق من RTL/LTR، أهداف اللمس (`>= 48dp`)، وحواف الشاشة الآمنة (`enableEdgeToEdge`).
5. **سلامة البيانات والأمان**: قواعد Zero-Trust في Firestore، عزل المستخدمين، تجزئة `PBKDF2-HMAC-SHA256`، ومدقق `DocumentSafetyValidator` للصور والوثائق المرفوعة.
6. **نسخة تشغيلية كاملة**: بناء APK/AAB نظيف دون بيانات وهمية أو واجهات غير متصلة.
7. **الملفات المصدرية المنظمة**: فصل كامل بين `ui/` و`viewmodel/` و`engine/` و`data/firebase/`.
8. **التوثيق**: هذا الدليل متاح مع لوحة فحص الجودة الحية داخل **لوحة التحكم الإدارية ← الجودة والإطلاق**.
