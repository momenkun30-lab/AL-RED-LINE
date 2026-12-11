# البرومبت الاحترافي لبناء تطبيق لوحة التحكم المستقلة (AL RED LINE Admin)

> **طريقة الاستخدام**: انسخ النص الموجود بالكامل داخل الصندوق أدناه وألصقه كما هو في مشروع جديد داخل Google AI Studio (Android App). تم بالفعل تهيئة قاعدة البيانات ونشر قواعد أمان المشرف العام (`firestore.rules`) داخل تطبيق **AL RED LINE** الرئيسي ليكون الربط فورياً ومباشراً.

---

```text
أنت مهندس Android أول (Kotlin + Jetpack Compose + Material 3) ومسؤول عن بناء تطبيق أندرويد مستقل للوحة التحكم الإدارية الشاملة باسم **AL RED LINE Admin** (لوحة قيادة المشرف العام لمنصة AL RED LINE العالمية).

======================================================================
1) إعدادات الربط الإلزامي بقاعدة بيانات AL RED LINE السحابية (حرج جداً)
======================================================================
يجب أن يتصل هذا التطبيق مباشرة بنفس مشروع Firebase ونفس قاعدة بيانات Firestore الموجودة لتطبيق AL RED LINE الرئيسي:

- **معرّف مشروع Firebase القائم (`project_id`)**: `gen-lang-client-0448585767`
  * إلزامي: عند تهيئة Firebase لهذا التطبيق، مرّر `project_id = "gen-lang-client-0448585767"` حرفياً حتى يتم تسجيل حزمة هذا التطبيق وبصمات التوقيع (SHA-1 / SHA-256) داخل نفس المشروع السحابي.
- **معرّف قاعدة بيانات Firestore المسمّاة (Named Database ID)**: `ai-studio-android-893b5639-f9c7-4498-810c-94a4a9d56727`
  * إلزامي وحرج: لا تستخدم `FirebaseFirestore.getInstance()` بدون معاملات، ولا تعتمد على أي قاعدة بيانات جديدة قد تُنشأ افتراضياً للمشروع الجديد. يجب تهيئة الاتصال صراحةً بالسطر التالي:
    `FirebaseFirestore.getInstance("ai-studio-android-893b5639-f9c7-4498-810c-94a4a9d56727")`
    (مع حفظ المعرّف كثابت/مورد نصي واضح قابل للتحقق).
- **قواعد الأمان السحابية (`firestore.rules`)**:
  * القواعد السحابية للربط بين التطبيقين منشورة ومعتمدة مسبقاً في قاعدة البيانات المسمّاة أعلاه. **لا تقم بتعديل أو استبدال أو إعادة نشر `firestore.rules`** حتى لا تتأثر قواعد تطبيق AL RED LINE الرئيسي.
- **المصادقة وبوابة المشرف العام (Zero-Trust)**:
  * استخدم **Google Sign-In عبر Jetpack Credential Manager (`GetSignInWithGoogleOption`) حصرياً**. يُمنع منعاً باتاً استخدام `signInAnonymously()` أو البريد/كلمة المرور.
  * حساب المشرف العام الوحيد المصرّح له في قواعد السحابة هو البريد الموثّق: `sdgenesis1@gmail.com`.
  * بعد تسجيل الدخول، تحقّق فوراً من أن `user.email.equals("sdgenesis1@gmail.com", ignoreCase = true) && user.isEmailVerified`. إذا سجّل أي حساب آخر الدخول، اعرض شاشة "وصول غير مصرّح به (Access Denied)" مع زر تسجيل الخروج ولا تفتح أي مستمع Firestore.
- **قواعد الكتابة الصارمة المتوافقة مع `firestore.rules`**:
  * استخدم دائماً `FieldValue.serverTimestamp()` لكل حقول `createdAt` و `updatedAt` و `lastActiveAt` (القواعد ترفض التواريخ المستقبلية أو غير `timestamp`).
  * لا ترسل أي حقول إضافية غير موجودة في المخطط أدناه لأن القواعد تطبّق `hasOnly(...)` و `hasAll(...)` بدقة.
  * عند تحديث أي مستند، أرسل فقط الحقول المسموح بتعديلها + `updatedAt = FieldValue.serverTimestamp()` ولا تغيّر `userId` أو `createdAt`.

======================================================================
2) مخطط قاعدة البيانات الكامل (12 مجموعة ومسار Firestore)
======================================================================

### أ) دليل المستخدمين الجذري: `/users/{userId}`
- القراءة: `db.collection("users").snapshots()` لجلب العدد الحقيقي للمستخدمين وجميع بياناتهم لحظياً.
- الحقول الدقيقة:
  * `userId` (String), `displayName` (String <= 120), `email` (String <= 160)
  * `role` (String ضمن الأدوار الثمانية: `REGULAR_USER`, `PROFILE_OWNER`, `COMPANY_REPRESENTATIVE`, `INSTITUTION_REPRESENTATIVE`, `ENTITY_MANAGER`, `ACHIEVEMENT_AUDITOR`, `MODERATOR`, `SYSTEM_ADMIN`)
  * `authProvider` (`GOOGLE` | `EMAIL_LOCAL`)
  * `emailVerified` (Boolean)
  * `suspended` (Boolean)
  * `suspendedReason` (String <= 400)
  * `ownedEntityCount` (Int 0..500)
  * `lastActiveAt` (Timestamp), `createdAt` (Timestamp), `updatedAt` (Timestamp)
- الحقول القابلة للتحديث بواسطة المشرف العام:
  `displayName`, `email`, `role`, `emailVerified`, `suspended`, `suspendedReason`, `ownedEntityCount`, `lastActiveAt`, `updatedAt`.
- ملاحظة مزامنة: عند تغيير دور مستخدم (`role`) في `/users/{userId}`، حدّث أيضاً حقل `role` و `updatedAt` في `/users/{userId}/account_profile/main` إذا كان المستند موجوداً.

### ب) التحكم الفوري بالتطبيق: `/system_config/global`
- القراءة والكتابة: مستند واحد `db.collection("system_config").document("global")` يستمع إليه تطبيق AL RED LINE لحظياً.
- الحقول الدقيقة (مطلوبة جميعها عند الإنشاء أو التحديث الكامل):
  * `maintenanceMode` (Boolean) — عند تفعيله يظهر فوراً غطاء وضع الصيانة الكامل لجميع المستخدمين غير المشرفين.
  * `maintenanceMessageAr` (String <= 600), `maintenanceMessageEn` (String <= 600)
  * `allowNewEntitySubmissions` (Boolean) — تفعيل/إيقاف إضافة كيانات جديدة.
  * `allowAchievementSubmissions` (Boolean) — تفعيل/إيقاف تسجيل إنجازات جديدة.
  * `allowGlobalSearch` (Boolean) — تفعيل/إيقاف محرك البحث العالمي.
  * `disabledCategoryIds` (List<String>, حد أقصى 30) — معرّفات التصنيفات المعطّلة فورياً من القائمة التالية الـ 16:
    `doctors`, `people`, `companies`, `schools`, `hospitals`, `products`, `cars`, `phones`, `games`, `institutions`, `animals`, `stores`, `sports`, `arts`, `science`, `technology`.
  * `bannerMessageAr` (String <= 300), `bannerMessageEn` (String <= 300), `bannerActive` (Boolean) — الشريط الإعلاني العلوي الحي.
  * `updatedByEmail` (String <= 160 — بريد المشرف `sdgenesis1@gmail.com`)
  * `updatedAt` (Timestamp عبر `FieldValue.serverTimestamp()`).

### ج) البث الجماعي والإشعارات العامة: `/system_announcements/{announcementId}`
- القراءة والكتابة: `db.collection("system_announcements")`. أي إعلان بحالة `active = true` يصل فوراً لصندوق إشعارات جميع مستخدمي AL RED LINE.
- الحقول الدقيقة:
  * `titleAr` (String 1..180), `titleEn` (String 1..180)
  * `bodyAr` (String 1..1200), `bodyEn` (String 1..1200)
  * `severity` (`INFO` | `WARNING` | `CRITICAL`)
  * `active` (Boolean)
  * `authorEmail` (String <= 160 — `sdgenesis1@gmail.com`)
  * `createdAt` (Timestamp), `updatedAt` (Timestamp)
- عند التعديل: أبقِ `createdAt` كما هو، وحدّث باقي الحقول + `updatedAt`.

### د) مجموعات الحوكمة عبر جميع المستخدمين (استعلام عبر `collectionGroup` وتحديث عبر المسار الدقيق `/users/{doc.userId}/<subcollection>/{doc.id}`):
1. **الإنجازات المستقلة (`verified_achievements`)**:
   * القراءة الشاملة: `db.collectionGroup("verified_achievements").snapshots()`
   * الحقول المهمة: `userId`, `titleAr`, `titleEn`, `descriptionAr`, `descriptionEn`, `entityId`, `entityNameAr`, `entityNameEn`, `achievedDate`, `locationAr`, `locationEn`, `spatialBucket`, `domainLabelAr`, `domainLabelEn`, `temporalPeriodAr`, `temporalPeriodEn`, `evidenceDocuments` (List<String>), `verificationSources` (List<String>), `verificationTier`, `auditNoteAr`, `auditNoteEn`.
   * المستويات الخمسة لـ `verificationTier`: `UNVERIFIED`, `UNDER_REVIEW`, `PARTIALLY_VERIFIED`, `VERIFIED`, `INDEPENDENTLY_CERTIFIED`.
   * **شرط أمان إلزامي في القواعد**: لا يمكن الترقية إلى `VERIFIED` أو `INDEPENDENTLY_CERTIFIED` إلا إذا كانت قائمتا `evidenceDocuments` و `verificationSources` غير فارغتين (على الأقل عنصر واحد في كل منهما).
   * الحقول المسموح بتحديثها: `verificationTier`, `evidenceDocuments`, `verificationSources`, `auditNoteAr`, `auditNoteEn`, `updatedAt`.
2. **طلبات ملكية الكيانات (`entity_claims`)**:
   * القراءة الشاملة: `db.collectionGroup("entity_claims").snapshots()`
   * الحقول المهمة: `userId`, `claimType` (`CREATE_ENTITY_PROFILE`, `CLAIM_COMPANY_OWNERSHIP`, `VERIFY_SCHOOL_PROFILE`, `VERIFY_PERSONAL_IDENTITY`), `targetEntityId`, `targetEntityNameAr`, `targetEntityNameEn`, `entityTypeId`, `requesterName`, `requesterRole`, `evidenceReference`, `justificationAr`, `justificationEn`, `status` (`PENDING`, `APPROVED`, `REJECTED`), `reviewerNoteAr`, `reviewerNoteEn`, `submittedDate`.
   * الحقول المسموح بتحديثها: `status`, `reviewerNoteAr`, `reviewerNoteEn`, `updatedAt`.
3. **طلبات التوثيق والاعتراضات (`verification_requests`)**:
   * القراءة الشاملة: `db.collectionGroup("verification_requests").snapshots()`
   * الحقول المهمة: `userId`, `applicantNameAr`, `applicantNameEn`, `titleAr`, `titleEn`, `categoryNameAr`, `categoryNameEn`, `spatialScopeAr`, `spatialScopeEn`, `temporalScopeAr`, `temporalScopeEn`, `documentReference`, `submittedDate`, `status` (`PENDING`, `APPROVED`, `REJECTED`).
   * الحقول المسموح بتحديثها: `status`, `updatedAt`.
4. **السجل التاريخي والأرقام القياسية (`historical_records`)**:
   * القراءة الشاملة: `db.collectionGroup("historical_records").snapshots()`
   * الحالات الخمس لـ `recordStatus`: `STILL_STANDING`, `BROKEN`, `EXPIRED`, `NO_LONGER_ACHIEVABLE`, `BEST_IN_ERA`.
   * الحقول المسموح بتحديثها: `recordStatus`, `brokenByRecordId`, `statusNoteAr`, `statusNoteEn`, `verificationTier`, `evidenceDocuments`, `verificationSources`, `updatedAt`.
5. **الألقاب الموثّقة (`verified_titles`)**:
   * القراءة الشاملة: `db.collectionGroup("verified_titles").snapshots()`
   * الحقول المسموح بتحديثها: `active`, `verificationTier`, `evidenceDocuments`, `verificationSources`, `updatedAt`.
6. **الكيانات (`entities`)**:
   * القراءة الشاملة: `db.collectionGroup("entities").snapshots()`
   * الحقول المهمة: `userId`, `categoryId`, `entityType`, `geoNodeId`, `score`, `eventYear`, `projected`, `nameAr`, `nameEn`, `countryOrOriginAr`, `countryOrOriginEn`, `highlightAr`, `highlightEn`, `summaryAr`, `summaryEn`, `proofCode`.
   * الحقول المسموح بتحديثها: `score`, `classificationIds`, `geoNodeId`, `latitude`, `longitude`, `eventYear`, `eventMonth`, `eventDay`, `projected`, `highlightAr`, `highlightEn`, `summaryAr`, `summaryEn`, `updatedAt` (وكذلك يسمح بحذف الكيان `delete`).
7. **التصنيفات (`classifications`)**:
   * القراءة الشاملة: `db.collectionGroup("classifications").snapshots()`
   * الحقول المسموح بتحديثها: `titleAr`, `titleEn`, `metricLabelAr`, `metricLabelEn`, `active`, `updatedAt` (وكذلك الحذف `delete`).

======================================================================
3) الوحدات الأربع الوظيفية المطلوبة في تطبيق لوحة التحكم
======================================================================
ابنِ تطبيقاً متكاملاً يعمل ببيانات حقيقية 100% من Firestore (بدون أي بيانات وهمية أو أزرار غير فعالة) مقسماً إلى 4 شاشات رئيسية متكيفة مع الهاتف (NavigationBar) والتابلت (NavigationRail + List-Detail):

1. **شاشة القيادة والإحصاءات الحية (Overview / Command Center)**:
   - بطاقات KPI حية ومباشرة:
     * **إجمالي المستخدمين** (العدد الدقيق من `/users`) + تفصيل (نشط / محظور / توزيع الأدوار الثمانية).
     * إجمالي الكيانات المسجلة، إجمالي الإنجازات الموثّقة، وعدد الطلبات المعلّقة (`PENDING` في `entity_claims` + `verification_requests` + `UNDER_REVIEW` في `verified_achievements`).
   - مفتاح طوارئ سريع لتشغيل/إيقاف **وضع الصيانة (`maintenanceMode`)** مع مؤشر حالة حي (Live Online / Maintenance Active).
   - ملخص أحدث المستخدمين المسجّلين وأحدث الإشعارات العامة المنشورة.

2. **شاشة إدارة المستخدمين والأدوار والحظر (Users & RBAC)**:
   - قائمة حية بجميع مستخدمي `/users` مع شريط بحث (بالاسم أو البريد أو `userId`) وفلاتر (الكل / نشط / محظور / حسب الدور).
   - بطاقة كل مستخدم تعرض: الاسم، البريد، الدور الحالي بشارة ملونة، حالة التوثيق، عدد الكيانات، حالة الحظر، وآخر نشاط.
   - نافذة تفصيلية لكل مستخدم تتيح:
     * **تغيير الدور** ضمن الأدوار الثمانية مع مزامنة `/users/{uid}` و `/users/{uid}/account_profile/main`.
     * **حظر / فك حظر المستخدم** (`suspended = true/false`) مع حقل إجباري لكتابة سبب الحظر (`suspendedReason`) ليظهر فوراً للمستخدم داخل تطبيق AL RED LINE.
     * معاينة سريعة للكيانات والطلبات المرتبطة بهذا المستخدم.

3. **شاشة طابور الاعتماد والحوكمة (Approvals & Governance)**:
   - تبويبات فرعية داخلية:
     * **الإنجازات (5-Tier Audit)**: عرض كل إنجاز مع أدلته ومصادره، وزر ترقية/تعديل `verificationTier` عبر المستويات الخمسة مع إمكانية إضافة دليل/مصدر وملاحظة تدقيق ثنائية اللغة (وتنبيه تلقائي إذا حاول المشرف الترقية إلى `VERIFIED` بدون أدلة ومصادر).
     * **طلبات ملكية الكيانات (`entity_claims`)**: عرض تفاصيل الطلب والمرجع والمبرر، مع أزرار **اعتماد (`APPROVED`)** أو **رفض (`REJECTED`)** مع إدخال `reviewerNoteAr` و `reviewerNoteEn`.
     * **طلبات التوثيق والاعتراضات (`verification_requests`)**: أزرار اعتماد/رفض فورية وتصفية حسب الحالة (`PENDING` / `APPROVED` / `REJECTED`).
     * **الأرقام القياسية والألقاب (`historical_records` و `verified_titles`)**: تحديث حالة الرقم القياسي بين الحالات الخمس، وتفعيل/إلغاء تفعيل الألقاب الموثّقة.

4. **شاشة التحكم الفوري والكيانات والبث العام (Remote Control, Entities & Broadcast)**:
   - **قسم التحكم الفوري بالتطبيق (`/system_config/global`)**:
     * مفتاح تفعيل **وضع الصيانة (`maintenanceMode`)** + حقول تحرير رسالتي الصيانة بالعربية والإنجليزية.
     * مفاتيح إيقاف/تشغيل الميزات لحظياً: السماح بإضافة كيانات جديدة (`allowNewEntitySubmissions`)، السماح بتسجيل الإنجازات (`allowAchievementSubmissions`)، السماح بالبحث العالمي (`allowGlobalSearch`).
     * شبكة شرائح تفاعلية لتعطيل/تفعيل أي من التصنيفات الـ 16 (`disabledCategoryIds`) فوراً في تطبيق المستخدمين.
     * محرر **الشريط الإعلاني العلوي الحي** (`bannerActive`, `bannerMessageAr`, `bannerMessageEn`) + زر حفظ فوري مع إشعار تأكيد.
   - **قسم بث الإشعارات العامة (`/system_announcements`)**:
     * نموذج إنشاء ونشر إعلان عام جديد (عنوان عربي/إنجليزي، نص عربي/إنجليزي، مستوى الأهمية `INFO` / `WARNING` / `CRITICAL`، وحالة التفعيل `active`).
     * قائمة الإعلانات المنشورة مع أزرار تبديل التفعيل (إخفاء/إظهار لحظي) أو الحذف.
   - **قسم إدارة الكيانات والتصنيفات (`entities` & `classifications`)**:
     * استعراض وبحث في الكيانات والتصنيفات مع إمكانية تعديل النقاط/الملخص أو تفعيل/تعطيل التصنيف أو الحذف مع نافذة تأكيد.

======================================================================
4) الهوية البصرية ومعايير الجودة والاختبار
======================================================================
- **الهوية البصرية**: التزم بهوية **Orbital Gold & Deep Obsidian** المطابقة لتطبيق AL RED LINE:
  * الخلفيات: `#0A0A0D` (الأعمق)، `#16161A` (البطاقات)، `#1C1C21` (الأسطح المرتفعة).
  * الذهبي المداري: `#D4AF37` و `#F5D061`، الأخضر الموثّق: `#10B981`، الأحمر التحذيري: `#BA1A1A`، النص الأساسي: `#F2EFE9`.
- **اللغة والاتجاه**: العربية (RTL) كلغة افتراضية مع زر تبديل فوري بين العربية والإنجليزية (`AR` / `EN`) في الشريط العلوي.
- **المعمارية والواجهة**:
  * نمط MVVM مع `StateFlow` و `collectAsStateWithLifecycle` وإدارة واضحة لحالات التحميل والفراغ والأخطاء (`FirestoreErrorHandler`).
  * دعم كامل لـ `enableEdgeToEdge()` و `WindowInsets`، وأحجام لمس لا تقل عن `48.dp`، و `Modifier.testTag(...)` لكل عنصر تفاعلي، و `contentDescription` لكل أيقونة.
  * أنشئ أيقونة تطبيق مخصّصة (Adaptive Launcher Icon) بطابع الدرع الذهبي والخط الأحمر المداري.
- **التحقق قبل التسليم**: تأكد من نجاح البناء الكامل للتطبيق (`compile_applet`) وخلوّه من أي استدعاء لـ `signInAnonymously()` أو `FirebaseFirestore.getInstance()` بدون معرّف قاعدة البيانات المسمّاة.
```
