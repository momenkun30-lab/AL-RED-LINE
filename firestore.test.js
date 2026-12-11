const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');
const { describe, it, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');

const PROJECT_ID = 'gen-lang-client-0448585767';
const DATABASE_ID = 'ai-studio-android-893b5639-f9c7-4498-810c-94a4a9d56727';

let testEnv;

function nowTimestamp() {
  return new Date(Date.now() - 1000);
}

function validEntityPayload(userId) {
  const now = nowTimestamp();
  return {
    userId,
    categoryId: 'games',
    entityType: 'GAME_PLAYER',
    classificationIds: ['cls_free_fire_players'],
    geoNodeId: 'city:gb:london',
    latitude: 51.5072,
    longitude: -0.1276,
    score: 99.4,
    eventYear: 2026,
    eventMonth: 11,
    eventDay: 24,
    projected: false,
    nameAr: 'أليكس فالكو',
    nameEn: 'Alex Falco',
    initials: 'AF',
    countryOrOriginAr: 'المملكة المتحدة · أوروبا',
    countryOrOriginEn: 'United Kingdom · Europe',
    highlightAr: 'بطل السلسلة الأوروبية',
    highlightEn: 'EU Series Champion',
    summaryAr: 'أعلى لاعب تصنيفاً في أوروبا لعام 2026.',
    summaryEn: 'Highest-ranked Free Fire player in Europe 2026.',
    proofCode: '#EU-2026-01',
    proofAuthorityAr: 'لجنة الرياضات الإلكترونية الأوروبية',
    proofAuthorityEn: 'European Verified Esports Ledger',
    verifiedDate: '2026-11-24',
    createdAt: now,
    updatedAt: now,
  };
}

function validClassificationPayload(userId) {
  const now = nowTimestamp();
  return {
    userId,
    categoryId: 'schools',
    entityType: 'SCHOOL',
    titleAr: 'أفضل 100 مدرسة في تاريخ تونس',
    titleEn: 'Top 100 Schools in Tunisia History',
    metricLabelAr: 'مؤشر التميز التاريخي',
    metricLabelEn: 'Historical Excellence Index',
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validVerificationRequestPayload(userId) {
  const now = nowTimestamp();
  return {
    userId,
    applicantNameAr: 'سعد صديق',
    applicantNameEn: 'Saad Siddiq',
    titleAr: 'توثيق إنجاز عالمي 2026',
    titleEn: 'Global Achievement Proof 2026',
    categoryNameAr: 'الشركات',
    categoryNameEn: 'Companies',
    spatialScopeAr: 'العالم',
    spatialScopeEn: 'World',
    temporalScopeAr: 'النصف الأول من القرن 21',
    temporalScopeEn: '1st Half of 21st Century',
    documentReference: 'DOC-ARL-2026-999',
    submittedDate: '2026-11-25',
    status: 'PENDING',
    createdAt: now,
    updatedAt: now,
  };
}

function validSettingsPayload(userId) {
  const now = nowTimestamp();
  return {
    userId,
    language: 'AR',
    followedEntityIds: ['ent_alex_falco', 'ent_technova_corp'],
    seeded: true,
    phase5Seeded: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validRecognizedAchievementPayload(userId, tier = 'UNDER_REVIEW') {
  const now = nowTimestamp();
  return {
    userId,
    titleAr: 'إنجاز جراحة القلب المفتوح الدقيقة',
    titleEn: 'Micro-Invasive Cardiac Surgery Milestone',
    descriptionAr: 'تنفيذ 46 عملية جراحية معقدة بنسبة نجاح 99.4% موثقة بسجلات المستشفى.',
    descriptionEn: 'Completed 46 complex surgeries at 99.4% clinical success audited by hospital records.',
    entityId: 'ent_dr_tarig_khartoum',
    entityNameAr: 'بروفيسور طارق المأمون',
    entityNameEn: 'Prof. Tarig Al-Mamoun',
    achievedDate: '2026-11-18',
    locationAr: 'مدينة الخرطوم · السودان',
    locationEn: 'Khartoum City · Sudan',
    spatialBucket: 'CITY',
    domainId: 'doctors',
    domainLabelAr: 'الطب والجراحة',
    domainLabelEn: 'Medicine & Surgery',
    temporalPeriodAr: 'عام 2026',
    temporalPeriodEn: 'Year 2026',
    temporalBucket: 'YEAR',
    evidenceDocuments: ['DOC-MED-KRT-2026-01', 'AUDIT-CARDIAC-46'],
    verificationSources: ['Sudan Medical Council', 'Pan-African Cardiac Board'],
    verificationTier: tier,
    auditNoteAr: 'بانتظار المطابقة النهائية للمستندات.',
    auditNoteEn: 'Awaiting final institutional audit.',
    createdAt: now,
    updatedAt: now,
  };
}

function validHistoricalRecordPayload(userId, status = 'STILL_STANDING') {
  const now = nowTimestamp();
  return {
    userId,
    titleAr: 'أطول استمرارية أكاديمية موثّقة في شمال أفريقيا',
    titleEn: 'Longest Continuous Academic Legacy in North Africa',
    metricValueAr: '1,289 عاماً (منذ 737م)',
    metricValueEn: '1,289 Years (Since 737 CE)',
    descriptionAr: 'سجل تاريخي موثّق للاستمرارية التعليمية والمنهجية في تونس.',
    descriptionEn: 'Verified multi-century educational continuity documented in Tunisian archives.',
    entityId: 'ent_zitouna_academy',
    entityNameAr: 'جامع الزيتونة التاريخي',
    entityNameEn: 'Ez-Zitouna Historical Academy',
    achievedDate: '0737-01-01',
    locationAr: 'تونس · أفريقيا',
    locationEn: 'Tunisia · Africa',
    spatialBucket: 'COUNTRY',
    domainId: 'schools',
    domainLabelAr: 'التعليم والمدارس',
    domainLabelEn: 'Education & Schools',
    temporalPeriodAr: 'التاريخ الكامل',
    temporalPeriodEn: 'Full History',
    temporalBucket: 'FULL_HISTORY',
    evidenceDocuments: ['UNESCO-TUN-737', 'TUN-NAT-ARCHIVE-01'],
    verificationSources: ['National Archives of Tunisia', 'UNESCO Heritage Registry'],
    verificationTier: 'INDEPENDENTLY_CERTIFIED',
    recordStatus: status,
    statusNoteAr: 'لا يزال قائماً كأقدم سجل تعليمي موثّق بالمنطقة.',
    statusNoteEn: 'Still standing as the oldest continuous verified academic record in the region.',
    createdAt: now,
    updatedAt: now,
  };
}

function validVerifiedTitlePayload(userId) {
  const now = nowTimestamp();
  return {
    userId,
    titleAr: 'أفضل لاعب في أوروبا لعام 2026',
    titleEn: 'Best Player in Europe 2026',
    entityId: 'ent_alex_falco',
    entityNameAr: 'أليكس فالكو (Alex Falco)',
    entityNameEn: 'Alex Falco',
    classificationId: 'cls_free_fire_players',
    classificationLabelAr: 'أفضل 100 لاعب Free Fire في أوروبا',
    classificationLabelEn: 'Top 100 Free Fire Players in Europe',
    spatialScopeAr: 'أوروبا',
    spatialScopeEn: 'Europe',
    spatialBucket: 'CONTINENT',
    temporalPeriodAr: 'عام 2026',
    temporalPeriodEn: 'Year 2026',
    temporalBucket: 'YEAR',
    evidenceDocuments: ['EU-FF-FINAL-2026-01', 'BIOMETRIC-MATCH-LOG-99'],
    verificationSources: ['European Esports Federation', 'AL RED LINE Independent Audit Board'],
    linkedAchievementId: 'ach_eu_ff_2026',
    verificationTier: 'INDEPENDENTLY_CERTIFIED',
    awardedDate: '2026-11-24',
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function getDb(context) {
  return context.firestore(DATABASE_ID);
}

describe('AL RED LINE Firestore Security Rules (Phases 2-5)', () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        rules: fs.readFileSync('firestore.rules', 'utf8'),
        host: '127.0.0.1',
        port: 8085,
      },
    });
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  it('denies all unauthenticated reads and writes across all Phase 2 & Phase 5 collections', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    await assertFails(anonDb.collection('users/alice/entities').doc('ent_1').get());
    await assertFails(anonDb.collection('users/alice/entities').get());
    await assertFails(
      anonDb.collection('users/alice/entities').doc('ent_1').set(validEntityPayload('alice'))
    );
    await assertFails(
      anonDb.collection('users/alice/verified_achievements').get()
    );
    await assertFails(
      anonDb
        .collection('users/alice/verified_achievements')
        .doc('ach_1')
        .set(validRecognizedAchievementPayload('alice'))
    );
    await assertFails(
      anonDb
        .collection('users/alice/historical_records')
        .doc('rec_1')
        .set(validHistoricalRecordPayload('alice'))
    );
    await assertFails(
      anonDb
        .collection('users/alice/verified_titles')
        .doc('title_1')
        .set(validVerifiedTitlePayload('alice'))
    );
  });

  it('allows owner full CRUD on Phase 2 collections (entities, classifications, verification_requests, settings)', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));

    const entRef = aliceDb.collection('users/alice/entities').doc('ent_alex_falco');
    await assertSucceeds(entRef.set(validEntityPayload('alice')));
    await assertSucceeds(entRef.get());
    await assertSucceeds(aliceDb.collection('users/alice/entities').get());
    await assertSucceeds(entRef.update({ score: 99.8, updatedAt: nowTimestamp() }));

    const clsRef = aliceDb.collection('users/alice/classifications').doc('cls_tn_schools');
    await assertSucceeds(clsRef.set(validClassificationPayload('alice')));
    await assertSucceeds(aliceDb.collection('users/alice/classifications').get());
    await assertSucceeds(clsRef.update({ active: false, updatedAt: nowTimestamp() }));

    const reqRef = aliceDb.collection('users/alice/verification_requests').doc('req_201');
    await assertSucceeds(reqRef.set(validVerificationRequestPayload('alice')));
    await assertSucceeds(aliceDb.collection('users/alice/verification_requests').get());
    await assertSucceeds(reqRef.update({ status: 'APPROVED', updatedAt: nowTimestamp() }));

    const setRef = aliceDb.collection('users/alice/settings').doc('profile');
    await assertSucceeds(setRef.set(validSettingsPayload('alice')));
    await assertSucceeds(
      setRef.update({
        language: 'EN',
        followedEntityIds: ['ent_alex_falco'],
        phase5Seeded: true,
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(entRef.delete());
  });

  it('allows owner full CRUD & 5-tier verification promotion on Phase 5 collections', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));

    // 1. Recognized Achievement: create UNDER_REVIEW -> promote to VERIFIED -> promote to INDEPENDENTLY_CERTIFIED
    const achRef = aliceDb.collection('users/alice/verified_achievements').doc('ach_cardiac_2026');
    await assertSucceeds(achRef.set(validRecognizedAchievementPayload('alice', 'UNDER_REVIEW')));
    await assertSucceeds(aliceDb.collection('users/alice/verified_achievements').get());
    await assertSucceeds(
      achRef.update({
        verificationTier: 'VERIFIED',
        auditNoteAr: 'تم التحقق من السجلات الجراحية.',
        auditNoteEn: 'Surgical records audited and verified.',
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      achRef.update({
        verificationTier: 'INDEPENDENTLY_CERTIFIED',
        updatedAt: nowTimestamp(),
      })
    );

    // 2. Historical Record: create STILL_STANDING -> transition to BROKEN with successor ID
    const recRef = aliceDb.collection('users/alice/historical_records').doc('rec_zitouna_737');
    await assertSucceeds(recRef.set(validHistoricalRecordPayload('alice', 'STILL_STANDING')));
    await assertSucceeds(aliceDb.collection('users/alice/historical_records').get());
    await assertSucceeds(
      recRef.update({
        recordStatus: 'BROKEN',
        brokenByRecordId: 'rec_successor_2026',
        statusNoteAr: 'تم تحطيمه بواسطة سجل أحدث.',
        statusNoteEn: 'Broken by a newer verified record.',
        updatedAt: nowTimestamp(),
      })
    );

    // 3. Verified Title: create with verified evidence -> toggle active
    const titleRef = aliceDb.collection('users/alice/verified_titles').doc('title_eu_player_2026');
    await assertSucceeds(titleRef.set(validVerifiedTitlePayload('alice')));
    await assertSucceeds(aliceDb.collection('users/alice/verified_titles').get());
    await assertSucceeds(
      titleRef.update({
        active: false,
        updatedAt: nowTimestamp(),
      })
    );
  });

  it('denies cross-user reads, lists, writes, updates, and deletes across Phase 5 collections', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));
    const bobDb = getDb(testEnv.authenticatedContext('bob'));

    await assertSucceeds(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_1')
        .set(validRecognizedAchievementPayload('alice'))
    );
    await assertSucceeds(
      aliceDb
        .collection('users/alice/historical_records')
        .doc('rec_1')
        .set(validHistoricalRecordPayload('alice'))
    );
    await assertSucceeds(
      aliceDb
        .collection('users/alice/verified_titles')
        .doc('title_1')
        .set(validVerifiedTitlePayload('alice'))
    );

    await assertFails(bobDb.collection('users/alice/verified_achievements').get());
    await assertFails(
      bobDb
        .collection('users/alice/verified_achievements')
        .doc('ach_1')
        .update({ verificationTier: 'VERIFIED', updatedAt: nowTimestamp() })
    );
    await assertFails(bobDb.collection('users/alice/historical_records').get());
    await assertFails(
      bobDb
        .collection('users/alice/historical_records')
        .doc('rec_1')
        .update({ recordStatus: 'EXPIRED', updatedAt: nowTimestamp() })
    );
    await assertFails(bobDb.collection('users/alice/verified_titles').get());
    await assertFails(bobDb.collection('users/alice/verified_titles').doc('title_1').delete());
  });

  it('enforces Phase 5 strict verification gates and rejects cosmetic titles or evidence-free verification', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));

    // Reject VERIFIED achievement when evidenceDocuments or verificationSources are empty
    await assertFails(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_no_evidence')
        .set({
          ...validRecognizedAchievementPayload('alice', 'VERIFIED'),
          evidenceDocuments: [],
        })
    );
    await assertFails(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_no_sources')
        .set({
          ...validRecognizedAchievementPayload('alice', 'INDEPENDENTLY_CERTIFIED'),
          verificationSources: [],
        })
    );

    // UNVERIFIED achievement with empty evidence IS allowed to be submitted for audit
    await assertSucceeds(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_unverified_ok')
        .set({
          ...validRecognizedAchievementPayload('alice', 'UNVERIFIED'),
          evidenceDocuments: [],
          verificationSources: [],
        })
    );

    // Reject invalid verificationTier enum
    await assertFails(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_bad_tier')
        .set({
          ...validRecognizedAchievementPayload('alice'),
          verificationTier: 'FAKE_GOLD_TIER',
        })
    );

    // Reject invalid historical recordStatus enum
    await assertFails(
      aliceDb
        .collection('users/alice/historical_records')
        .doc('rec_bad_status')
        .set({
          ...validHistoricalRecordPayload('alice'),
          recordStatus: 'INVENTED_STATUS',
        })
    );

    // Reject cosmetic/unverified titles (tier < VERIFIED or missing evidence)
    await assertFails(
      aliceDb
        .collection('users/alice/verified_titles')
        .doc('title_unverified')
        .set({
          ...validVerifiedTitlePayload('alice'),
          verificationTier: 'UNVERIFIED',
        })
    );
    await assertFails(
      aliceDb
        .collection('users/alice/verified_titles')
        .doc('title_under_review')
        .set({
          ...validVerifiedTitlePayload('alice'),
          verificationTier: 'UNDER_REVIEW',
        })
    );
    await assertFails(
      aliceDb
        .collection('users/alice/verified_titles')
        .doc('title_no_evidence')
        .set({
          ...validVerifiedTitlePayload('alice'),
          evidenceDocuments: [],
        })
    );

    // Reject ghost/extra fields & immutable createdAt mutations on Phase 5 docs
    await assertFails(
      aliceDb
        .collection('users/alice/verified_titles')
        .doc('title_ghost')
        .set({
          ...validVerifiedTitlePayload('alice'),
          isAdminApproved: true,
        })
    );
    const achRef = aliceDb.collection('users/alice/verified_achievements').doc('ach_immut');
    await assertSucceeds(achRef.set(validRecognizedAchievementPayload('alice', 'UNVERIFIED')));
    await assertFails(
      achRef.update({ titleAr: 'Tampered Title', updatedAt: nowTimestamp() })
    );
    await assertFails(
      achRef.update({ createdAt: new Date(Date.now() - 50000), updatedAt: nowTimestamp() })
    );
  });

  it('enforces Phase 6 account_profile and entity_claims ownership, 8-role enum, and claim immutability', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));
    const bobDb = getDb(testEnv.authenticatedContext('bob'));
    const now = nowTimestamp();

    const validProfile = {
      userId: 'alice',
      displayName: 'سعد صديق',
      email: 'alice@example.com',
      emailVerified: true,
      authProvider: 'GOOGLE',
      role: 'PROFILE_OWNER',
      bio: 'عضو موثق في منصة AL RED LINE',
      organization: 'SD GENESIS',
      locationLabel: 'الخرطوم · السودان',
      avatarLocalPath: '',
      ownedEntityIds: ['ent_saad_siddiq'],
      linkedPersonalEntityId: 'ent_saad_siddiq',
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    };

    const validClaim = {
      userId: 'alice',
      claimType: 'CLAIM_COMPANY_OWNERSHIP',
      targetEntityId: 'ent_technova_corp',
      targetEntityNameAr: 'تيك نوفا العالمية',
      targetEntityNameEn: 'TechNova Global',
      entityTypeId: 'company',
      requesterName: 'سعد صديق',
      requesterRole: 'COMPANY_REPRESENTATIVE',
      evidenceReference: 'CR-TECHNOVA-2026-881',
      justificationAr: 'مستند السجل التجاري وتفويض التمثيل الرسمي.',
      justificationEn: 'Commercial registry filing and corporate mandate.',
      status: 'PENDING',
      reviewerNoteAr: '',
      reviewerNoteEn: '',
      submittedDate: '2026-11-26',
      createdAt: now,
      updatedAt: now,
    };

    // Unauthenticated denied
    await assertFails(anonDb.collection('users/alice/account_profile').doc('main').set(validProfile));
    await assertFails(anonDb.collection('users/alice/entity_claims').doc('claim_1').set(validClaim));

    // Owner create, read, update succeed
    const profileRef = aliceDb.collection('users/alice/account_profile').doc('main');
    await assertSucceeds(profileRef.set(validProfile));
    await assertSucceeds(profileRef.get());
    await assertSucceeds(
      profileRef.update({
        displayName: 'Saad Siddiq',
        role: 'COMPANY_REPRESENTATIVE',
        updatedAt: nowTimestamp(),
      })
    );

    const claimRef = aliceDb.collection('users/alice/entity_claims').doc('claim_1');
    await assertSucceeds(claimRef.set(validClaim));
    await assertSucceeds(aliceDb.collection('users/alice/entity_claims').get());
    await assertSucceeds(
      claimRef.update({
        status: 'APPROVED',
        reviewerNoteAr: 'تمت المطابقة واعتماد الملكية.',
        reviewerNoteEn: 'Verified and ownership granted.',
        updatedAt: nowTimestamp(),
      })
    );

    // Cross-user access denied
    await assertFails(bobDb.collection('users/alice/account_profile').doc('main').get());
    await assertFails(bobDb.collection('users/alice/entity_claims').get());
    await assertFails(
      bobDb.collection('users/alice/entity_claims').doc('claim_1').update({
        status: 'REJECTED',
        updatedAt: nowTimestamp(),
      })
    );

    // Invalid role or claimType rejected
    await assertFails(
      profileRef.update({ role: 'SUPER_HACKER_ROLE', updatedAt: nowTimestamp() })
    );
    await assertFails(
      aliceDb.collection('users/alice/entity_claims').doc('claim_bad').set({
        ...validClaim,
        claimType: 'FAKE_CLAIM_TYPE',
      })
    );
    // Tampering with claim evidenceReference on update rejected
    await assertFails(
      claimRef.update({ evidenceReference: 'FORGED-999', updatedAt: nowTimestamp() })
    );
  });

  it('Phase 10 QA: verifies batch database read/write performance and zero unauthorized cross-tenant leakage', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice'));
    const malloryDb = getDb(testEnv.authenticatedContext('mallory'));
    const anonDb = getDb(testEnv.unauthenticatedContext());

    const startMs = Date.now();
    const writes = [];
    for (let i = 0; i < 15; i++) {
      writes.push(
        assertSucceeds(
          aliceDb
            .collection('users/alice/entities')
            .doc(`qa_batch_ent_${i}`)
            .set({ ...validEntityPayload('alice'), score: 85 + i * 0.5 })
        )
      );
    }
    await Promise.all(writes);
    const snap = await assertSucceeds(aliceDb.collection('users/alice/entities').get());
    const elapsedMs = Date.now() - startMs;

    if (snap.size !== 15) {
      throw new Error(`Expected 15 batch-persisted entities, got ${snap.size}`);
    }
    if (elapsedMs > 10000) {
      throw new Error(`Database batch performance exceeded SLA: ${elapsedMs}ms`);
    }

    // Confirm zero unauthorized access by unauthenticated or another signed-in user
    await assertFails(anonDb.collection('users/alice/entities').doc('qa_batch_ent_0').get());
    await assertFails(malloryDb.collection('users/alice/entities').get());
    await assertFails(
      malloryDb
        .collection('users/alice/entities')
        .doc('qa_batch_ent_0')
        .update({ score: 999999, updatedAt: nowTimestamp() })
    );
  });

  it('Admin Panel Linkage: enforces /users directory, Super-Admin governance, Email Spoofing defense, /system_config/global, and /system_announcements', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const spoofedAdminDb = getDb(
      testEnv.authenticatedContext('spoof_uid', { email: 'sdgenesis1@gmail.com', email_verified: false })
    );
    const superAdminDb = getDb(
      testEnv.authenticatedContext('admin_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );

    const now = nowTimestamp();
    const userDirDoc = (uid, email, role = 'REGULAR_USER') => ({
      userId: uid,
      displayName: uid === 'alice' ? 'Alice Member' : 'Bob Member',
      email,
      role,
      authProvider: 'GOOGLE',
      emailVerified: true,
      suspended: false,
      suspendedReason: '',
      ownedEntityCount: 1,
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    });

    // 1. Regular user cannot self-escalate role on create
    await assertFails(
      aliceDb.collection('users').doc('alice').set(userDirDoc('alice', 'alice@example.com', 'SYSTEM_ADMIN'))
    );
    // Regular user CAN create her own REGULAR_USER directory entry
    await assertSucceeds(
      aliceDb.collection('users').doc('alice').set(userDirDoc('alice', 'alice@example.com', 'REGULAR_USER'))
    );
    await assertSucceeds(
      bobDb.collection('users').doc('bob').set(userDirDoc('bob', 'bob@example.com', 'REGULAR_USER'))
    );

    // 2. Regular user CANNOT list /users, read bob, or self-promote/unsuspend
    await assertFails(aliceDb.collection('users').get());
    await assertFails(aliceDb.collection('users').doc('bob').get());
    await assertFails(
      aliceDb.collection('users').doc('alice').update({ role: 'SYSTEM_ADMIN', updatedAt: nowTimestamp() })
    );
    await assertFails(
      aliceDb.collection('users').doc('alice').update({ suspended: true, updatedAt: nowTimestamp() })
    );
    // Owner CAN update heartbeat & displayName
    await assertSucceeds(
      aliceDb.collection('users').doc('alice').update({
        displayName: 'Alice Updated',
        lastActiveAt: nowTimestamp(),
        updatedAt: nowTimestamp(),
      })
    );

    // 3. Red Team Email Spoofing Defense: email_verified=false MUST FAIL!
    await assertFails(spoofedAdminDb.collection('users').get());
    await assertFails(
      spoofedAdminDb.collection('users').doc('alice').update({ suspended: true, updatedAt: nowTimestamp() })
    );

    // 4. Verified Super Admin CAN list /users (count === 2), update roles, and suspend users
    const allUsersSnap = await assertSucceeds(superAdminDb.collection('users').get());
    if (allUsersSnap.size !== 2) {
      throw new Error(`Expected 2 users in directory, got ${allUsersSnap.size}`);
    }
    await assertSucceeds(
      superAdminDb.collection('users').doc('alice').update({
        role: 'ACHIEVEMENT_AUDITOR',
        suspended: true,
        suspendedReason: 'Policy review in progress',
        updatedAt: nowTimestamp(),
      })
    );
    // Alice can read her own suspended status, cannot clear it
    const aliceSelf = await assertSucceeds(aliceDb.collection('users').doc('alice').get());
    if (aliceSelf.data().suspended !== true) {
      throw new Error('Expected alice suspended status to be visible to alice');
    }
    await assertFails(
      aliceDb.collection('users').doc('alice').update({ suspended: false, updatedAt: nowTimestamp() })
    );

    // 5. Super Admin can read & audit another user's subcollections (verified_achievements) & collectionGroup
    await assertSucceeds(
      aliceDb
        .collection('users/alice/verified_achievements')
        .doc('ach_audit_1')
        .set(validRecognizedAchievementPayload('alice', 'UNDER_REVIEW'))
    );
    await assertSucceeds(superAdminDb.collectionGroup('verified_achievements').get());
    await assertSucceeds(
      superAdminDb.collection('users/alice/verified_achievements').doc('ach_audit_1').update({
        verificationTier: 'INDEPENDENTLY_CERTIFIED',
        auditNoteAr: 'اعتماد نهائي من لوحة المشرف العام.',
        auditNoteEn: 'Certified by Super Admin Panel.',
        updatedAt: nowTimestamp(),
      })
    );

    // 6. Global Remote-Control Config (/system_config/global)
    const configPayload = {
      maintenanceMode: true,
      maintenanceMessageAr: 'نعمل على تحديث السجلات العالمية وسنعود قريباً.',
      maintenanceMessageEn: 'Upgrading global ledgers. Back shortly.',
      allowNewEntitySubmissions: false,
      allowAchievementSubmissions: true,
      allowGlobalSearch: true,
      disabledCategoryIds: ['cars'],
      bannerMessageAr: 'تم إطلاق التحديث الأمني الجديد.',
      bannerMessageEn: 'New security update deployed.',
      bannerActive: true,
      updatedByEmail: 'sdgenesis1@gmail.com',
      updatedAt: nowTimestamp(),
    };

    await assertFails(aliceDb.collection('system_config').doc('global').set(configPayload));
    await assertFails(spoofedAdminDb.collection('system_config').doc('global').set(configPayload));
    await assertSucceeds(superAdminDb.collection('system_config').doc('global').set(configPayload));

    // Signed-in regular user can read /system_config/global, cannot list or update; anon cannot read
    await assertFails(anonDb.collection('system_config').doc('global').get());
    await assertSucceeds(aliceDb.collection('system_config').doc('global').get());
    await assertFails(aliceDb.collection('system_config').get());
    await assertFails(
      aliceDb.collection('system_config').doc('global').update({ maintenanceMode: false, updatedAt: nowTimestamp() })
    );

    // 7. Global Broadcast Announcements (/system_announcements/{id})
    const activeAnn = {
      titleAr: 'إعلان رسمي هام',
      titleEn: 'Official Platform Notice',
      bodyAr: 'تم فتح باب توثيق إنجازات عام 2026.',
      bodyEn: '2026 achievement verification window is now open.',
      severity: 'INFO',
      active: true,
      authorEmail: 'sdgenesis1@gmail.com',
      createdAt: now,
      updatedAt: now,
    };
    const draftAnn = {
      ...activeAnn,
      titleEn: 'Draft Internal Notice',
      active: false,
    };

    await assertFails(aliceDb.collection('system_announcements').doc('ann_1').set(activeAnn));
    await assertFails(spoofedAdminDb.collection('system_announcements').doc('ann_1').set(activeAnn));
    await assertSucceeds(superAdminDb.collection('system_announcements').doc('ann_1').set(activeAnn));
    await assertSucceeds(superAdminDb.collection('system_announcements').doc('ann_draft').set(draftAnn));

    // Regular user MUST query with active == true; unfiltered list and inactive get are denied
    await assertFails(aliceDb.collection('system_announcements').get());
    await assertFails(aliceDb.collection('system_announcements').doc('ann_draft').get());
    const activeSnap = await assertSucceeds(
      aliceDb.collection('system_announcements').where('active', '==', true).get()
    );
    if (activeSnap.size !== 1) {
      throw new Error(`Expected 1 active announcement, got ${activeSnap.size}`);
    }
    // Super Admin can list all announcements (including drafts)
    const allAnnSnap = await assertSucceeds(superAdminDb.collection('system_announcements').get());
    if (allAnnSnap.size !== 2) {
      throw new Error(`Expected 2 total announcements for Super Admin, got ${allAnnSnap.size}`);
    }
  });

  it('Social Upgrade: enforces server-side RBAC, encrypted messaging isolation, groups, posts/comments, RED LINE VIDEO privacy, follows, notifications, and moderation report isolation', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const eveDb = getDb(testEnv.authenticatedContext('eve', { email: 'eve@example.com', email_verified: true }));
    const superAdminDb = getDb(
      testEnv.authenticatedContext('admin_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );
    const now = nowTimestamp();

    // 1. Server-side RBAC: regular user CANNOT self-escalate account_profile to SYSTEM_ADMIN
    await assertFails(
      aliceDb.collection('users/alice/account_profile').doc('main').set({
        userId: 'alice',
        displayName: 'Alice',
        email: 'alice@example.com',
        emailVerified: true,
        authProvider: 'GOOGLE',
        role: 'SYSTEM_ADMIN',
        bio: '',
        organization: '',
        locationLabel: '',
        avatarLocalPath: '',
        ownedEntityIds: [],
        notificationsEnabled: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    // 2. Public Profiles: regular user cannot self-verify; Super Admin CAN verify
    const profilePayload = (uid, name, verified = false) => ({
      userId: uid,
      displayName: name,
      username: uid,
      bio: 'AL RED LINE creator',
      avatarBase64: '',
      verified,
      verifiedLabel: verified ? 'Verified Official' : '',
      privateAccount: false,
      online: true,
      lastSeenAt: now,
      linkedEntityId: '',
      topAchievementSummary: '',
      topRankingSummary: '',
      privacyWhoCanMessage: 'EVERYONE',
      privacyOnlineStatus: 'EVERYONE',
      privacyLastSeen: 'EVERYONE',
      privacyGroupAdd: 'FOLLOWERS',
      allowMessageRequests: true,
      blockedUserIds: [],
      savedPostIds: [],
      savedVideoIds: [],
      followedEntityIds: [],
      notificationMutedTypes: [],
      createdAt: now,
      updatedAt: now,
    });

    await assertFails(aliceDb.collection('public_profiles').doc('alice').set(profilePayload('alice', 'Alice', true)));
    await assertSucceeds(aliceDb.collection('public_profiles').doc('alice').set(profilePayload('alice', 'Alice', false)));
    await assertSucceeds(bobDb.collection('public_profiles').doc('bob').set(profilePayload('bob', 'Bob', false)));
    await assertFails(aliceDb.collection('public_profiles').doc('alice').update({ verified: true, updatedAt: nowTimestamp() }));
    await assertSucceeds(
      superAdminDb.collection('public_profiles').doc('alice').update({
        verified: true,
        verifiedLabel: 'Verified Record Holder',
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(bobDb.collection('public_profiles').doc('alice').get());

    // 3. Direct Encrypted & Group Conversations + Messages (Participant Isolation)
    const convPayload = {
      conversationId: 'conv_alice_bob',
      type: 'DIRECT',
      title: '',
      avatarBase64: '',
      participantIds: ['alice', 'bob'],
      adminIds: ['alice'],
      creatorId: 'alice',
      lastMessagePreview: 'Encrypted message',
      lastMessageSenderId: 'alice',
      lastMessageType: 'TEXT',
      lastMessageAt: now,
      unreadByUser: { bob: 1 },
      pinnedByUserIds: [],
      archivedByUserIds: [],
      mutedByUserIds: [],
      typingUserIds: [],
      messageRequestPendingFor: [],
      encrypted: true,
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(aliceDb.collection('conversations').doc('conv_alice_bob').set(convPayload));
    await assertSucceeds(bobDb.collection('conversations').doc('conv_alice_bob').get());
    // Eve (non-participant) CANNOT read or write conversation or messages!
    await assertFails(eveDb.collection('conversations').doc('conv_alice_bob').get());

    const msgPayload = {
      conversationId: 'conv_alice_bob',
      participantIds: ['alice', 'bob'],
      senderId: 'alice',
      senderName: 'Alice',
      type: 'TEXT',
      bodyCiphertext: 'enc:v1:abc123ciphertext',
      encrypted: true,
      mediaBase64: '',
      mediaUrl: '',
      fileName: '',
      fileMimeType: '',
      mediaDurationSec: 0,
      replyToMessageId: '',
      replyToPreview: '',
      forwardedFromName: '',
      deliveryStatus: 'SENT',
      readByUserIds: ['alice'],
      edited: false,
      deleted: false,
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(
      aliceDb.collection('conversations/conv_alice_bob/messages').doc('msg_1').set(msgPayload)
    );
    await assertSucceeds(
      bobDb.collection('conversations/conv_alice_bob/messages').doc('msg_1').update({
        deliveryStatus: 'READ',
        readByUserIds: ['alice', 'bob'],
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(eveDb.collection('conversations/conv_alice_bob/messages').doc('msg_1').get());
    await assertFails(
      bobDb.collection('conversations/conv_alice_bob/messages').doc('msg_1').update({
        bodyCiphertext: 'forged_by_bob',
        updatedAt: nowTimestamp(),
      })
    );

    // 4. Community Posts + Reactions + Nested Comments
    const postPayload = {
      authorId: 'alice',
      authorName: 'Alice',
      authorAvatarBase64: '',
      authorVerified: true,
      postType: 'MIXED',
      textBody: 'Breaking global milestone in AL RED LINE!',
      imageBase64List: [],
      videoUrl: '',
      videoTitle: '',
      videoCoverBase64: '',
      videoDurationSec: 0,
      category: 'achievements',
      hashtags: ['ALRedLine', 'Global2026'],
      linkedEntityId: 'ent_alex_falco',
      likedByUserIds: [],
      reactionsByUser: {},
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 1,
      visibility: 'PUBLIC',
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(aliceDb.collection('social_posts').doc('post_1').set(postPayload));
    // Bob can react/like/increment commentsCount, but CANNOT edit Alice's textBody or delete her post
    await assertSucceeds(
      bobDb.collection('social_posts').doc('post_1').update({
        likedByUserIds: ['bob'],
        reactionsByUser: { bob: 'FIRE' },
        commentsCount: 1,
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      bobDb.collection('social_posts').doc('post_1').update({
        textBody: 'Hacked post body',
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(bobDb.collection('social_posts').doc('post_1').delete());

    const commentPayload = {
      parentId: 'post_1',
      replyToCommentId: '',
      authorId: 'bob',
      authorName: 'Bob',
      authorVerified: false,
      text: 'Incredible verified record!',
      likedByUserIds: [],
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(bobDb.collection('social_posts/post_1/comments').doc('c_1').set(commentPayload));

    // 5. RED LINE VIDEO Privacy & Interactions
    const videoPayload = (privacy) => ({
      creatorId: 'alice',
      creatorName: 'Alice',
      creatorAvatarBase64: '',
      creatorVerified: true,
      title: 'Top 100 Global Champions Documentary',
      description: 'Official highlight reel.',
      category: 'Sports',
      hashtags: ['RedLineVideo'],
      privacy,
      videoStreamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4',
      coverBase64: '',
      durationSec: 120,
      qualityLabels: ['Auto', '1080p', '720p', '480p'],
      likedByUserIds: [],
      viewsCount: 10,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: now,
      updatedAt: now,
    });
    await assertSucceeds(aliceDb.collection('social_videos').doc('vid_pub').set(videoPayload('PUBLIC')));
    await assertSucceeds(aliceDb.collection('social_videos').doc('vid_priv').set(videoPayload('PRIVATE')));
    await assertSucceeds(bobDb.collection('social_videos').doc('vid_pub').get());
    await assertFails(bobDb.collection('social_videos').doc('vid_priv').get());
    await assertSucceeds(aliceDb.collection('social_videos').doc('vid_priv').get());

    // 6. Follow Graph + Private Request Acceptance
    await assertSucceeds(
      bobDb.collection('social_follows').doc('bob_alice').set({
        followerId: 'bob',
        followerName: 'Bob',
        targetId: 'alice',
        targetType: 'USER',
        targetName: 'Alice',
        status: 'PENDING',
        createdAt: now,
        updatedAt: now,
      })
    );
    // Only target (Alice) can approve PENDING -> ACTIVE
    await assertFails(bobDb.collection('social_follows').doc('bob_alice').update({ status: 'ACTIVE', updatedAt: nowTimestamp() }));
    await assertSucceeds(aliceDb.collection('social_follows').doc('bob_alice').update({ status: 'ACTIVE', updatedAt: nowTimestamp() }));

    // 7. Cross-User Notifications (Bob notifies Alice; Eve cannot read Alice's notifications)
    await assertSucceeds(
      bobDb.collection('user_notifications/alice/items').doc('notif_1').set({
        recipientId: 'alice',
        actorId: 'bob',
        actorName: 'Bob',
        type: 'NEW_FOLLOWER',
        titleAr: 'متابع جديد',
        titleEn: 'New Follower',
        bodyAr: 'بدأ Bob بمتابعتك',
        bodyEn: 'Bob started following you',
        targetRoute: 'social_profile/bob',
        targetId: 'bob',
        read: false,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(aliceDb.collection('user_notifications/alice/items').get());
    await assertFails(eveDb.collection('user_notifications/alice/items').get());
    await assertSucceeds(
      aliceDb.collection('user_notifications/alice/items').doc('notif_1').update({ read: true, updatedAt: nowTimestamp() })
    );

    // 8. Moderation Reports (Regular users create-only; Super-Admin exclusive read/review)
    await assertSucceeds(
      bobDb.collection('moderation_reports').doc('rep_1').set({
        reporterId: 'bob',
        reporterName: 'Bob',
        targetType: 'POST',
        targetId: 'post_1',
        targetOwnerId: 'alice',
        reasonCode: 'SPAM',
        details: 'Suspected duplicate link.',
        evidenceSnapshot: 'Breaking global milestone',
        status: 'OPEN',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertFails(bobDb.collection('moderation_reports').get());
    await assertFails(aliceDb.collection('moderation_reports').doc('rep_1').get());
    await assertSucceeds(superAdminDb.collection('moderation_reports').get());
    await assertSucceeds(
      superAdminDb.collection('moderation_reports').doc('rep_1').update({ status: 'RESOLVED', updatedAt: nowTimestamp() })
    );
  });

  it('Global Social Ecosystem: enforces RED LINE Stories privacy/viewer-only mutations, Messenger pins/stickers/location, Reels trim/watch-time, and Profile cover/pinned titles', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const now = nowTimestamp();

    // 1. RED LINE Stories: 24h expiry, viewer-only reaction/view updates, author-only edits/deletes
    const storyPayload = {
      authorId: 'alice',
      authorName: 'Alice',
      authorAvatarBase64: '',
      authorVerified: true,
      authorTopTitle: 'المركز #1 عالمياً · 2026',
      showTitleBadge: true,
      mediaType: 'TEXT_GRADIENT',
      mediaBase64: '',
      videoUrl: '',
      captionText: 'New verified global milestone today!',
      backgroundStyleId: 'crimson_obsidian',
      stickers: ['🏆', '🔥'],
      linkUrl: 'https://alredline.global/rankings',
      linkLabel: 'View Ranking',
      privacyMode: 'APPROVED_CLOSE_FOLLOWERS',
      allowedUserIds: ['bob'],
      hiddenUserIds: [],
      viewedByUserIds: [],
      reactionsByUser: {},
      expiresAtMillis: Date.now() + 24 * 60 * 60 * 1000,
      createdAt: now,
      updatedAt: now,
    };

    await assertFails(anonDb.collection('social_stories').doc('story_1').set(storyPayload));
    await assertSucceeds(aliceDb.collection('social_stories').doc('story_1').set(storyPayload));
    await assertSucceeds(bobDb.collection('social_stories').doc('story_1').get());

    // Viewer Bob CAN record view + reaction, CANNOT tamper captionText or delete Alice's story
    await assertSucceeds(
      bobDb.collection('social_stories').doc('story_1').update({
        viewedByUserIds: ['bob'],
        reactionsByUser: { bob: '🔥' },
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      bobDb.collection('social_stories').doc('story_1').update({
        captionText: 'Tampered by Bob',
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(bobDb.collection('social_stories').doc('story_1').delete());

    // 2. Messenger: Pinned message, Sticker, and Opt-In GPS Location message
    const convPayload = {
      conversationId: 'conv_eco_ab',
      type: 'DIRECT',
      title: '',
      avatarBase64: '',
      participantIds: ['alice', 'bob'],
      adminIds: ['alice'],
      creatorId: 'alice',
      lastMessagePreview: '📍 Location shared',
      lastMessageSenderId: 'alice',
      lastMessageType: 'LOCATION',
      lastMessageAt: now,
      unreadByUser: { bob: 1 },
      pinnedByUserIds: [],
      archivedByUserIds: [],
      mutedByUserIds: [],
      typingUserIds: [],
      messageRequestPendingFor: [],
      pinnedMessageId: 'msg_loc_1',
      pinnedMessagePreview: '📍 Khartoum Stadium',
      encrypted: true,
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(aliceDb.collection('conversations').doc('conv_eco_ab').set(convPayload));
    await assertSucceeds(
      aliceDb.collection('conversations/conv_eco_ab/messages').doc('msg_loc_1').set({
        conversationId: 'conv_eco_ab',
        participantIds: ['alice', 'bob'],
        senderId: 'alice',
        senderName: 'Alice',
        type: 'LOCATION',
        bodyCiphertext: 'enc:v1:loc_payload',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: '',
        fileName: '',
        fileMimeType: '',
        mediaDurationSec: 0,
        stickerId: '',
        latitude: 15.5007,
        longitude: 32.5599,
        locationLabel: 'Khartoum, Sudan',
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        readByUserIds: ['alice'],
        edited: false,
        deleted: false,
        createdAt: now,
        updatedAt: now,
      })
    );
    // Reject out-of-range latitude
    await assertFails(
      aliceDb.collection('conversations/conv_eco_ab/messages').doc('msg_bad_loc').set({
        conversationId: 'conv_eco_ab',
        participantIds: ['alice', 'bob'],
        senderId: 'alice',
        senderName: 'Alice',
        type: 'LOCATION',
        bodyCiphertext: 'enc:v1:bad',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: '',
        fileName: '',
        fileMimeType: '',
        mediaDurationSec: 0,
        latitude: 199.0,
        longitude: 32.0,
        locationLabel: 'Invalid',
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        readByUserIds: ['alice'],
        edited: false,
        deleted: false,
        createdAt: now,
        updatedAt: now,
      })
    );

    // 3. Reels trim metadata + viewer watch-time telemetry
    await assertSucceeds(
      aliceDb.collection('social_videos').doc('reel_trim_1').set({
        creatorId: 'alice',
        creatorName: 'Alice',
        creatorAvatarBase64: '',
        creatorVerified: true,
        title: 'Championship Clutch Reel',
        description: 'Trimmed 15s highlight',
        category: 'Gaming',
        hashtags: ['RedLineReels'],
        privacy: 'PUBLIC',
        videoStreamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4',
        coverBase64: '',
        durationSec: 15,
        trimStartMs: 2000,
        trimEndMs: 17000,
        audioTrackTitle: 'AL RED LINE Original Audio',
        isVertical: true,
        qualityLabels: ['Auto', '1080p', '720p'],
        likedByUserIds: [],
        viewsCount: 1,
        commentsCount: 0,
        sharesCount: 0,
        watchTimeTotalSec: 0,
        watchSessionsCount: 0,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      bobDb.collection('social_videos').doc('reel_trim_1').update({
        watchTimeTotalSec: 14,
        watchSessionsCount: 1,
        viewsCount: 2,
        updatedAt: nowTimestamp(),
      })
    );

    // 4. Profile cover, realName, pinnedTitleIds (still blocks self-verification!)
    await assertSucceeds(
      aliceDb.collection('public_profiles').doc('alice').set({
        userId: 'alice',
        displayName: 'Alice Champion',
        username: 'alice_champion',
        realName: 'Alice Al-Mansoor',
        showRealName: true,
        bio: 'Verified global leader',
        avatarBase64: '',
        coverBase64: 'data:image/jpeg;base64,/9j/4AAQ',
        verified: false,
        verifiedLabel: '',
        privateAccount: false,
        online: true,
        lastSeenAt: now,
        linkedEntityId: 'ent_alex_falco',
        topAchievementSummary: 'World #1 2026',
        topRankingSummary: 'Rank #1 Global',
        showTitlesInPosts: true,
        showTitlesInStories: true,
        pinnedTitleIds: ['title_world_1'],
        closeFollowerIds: ['bob'],
        interestCategories: ['Gaming', 'Technology'],
        privacyWhoCanMessage: 'EVERYONE',
        privacyOnlineStatus: 'EVERYONE',
        privacyLastSeen: 'EVERYONE',
        privacyGroupAdd: 'FOLLOWERS',
        allowMessageRequests: true,
        blockedUserIds: [],
        savedPostIds: [],
        savedVideoIds: [],
        followedEntityIds: [],
        notificationMutedTypes: [],
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertFails(
      aliceDb.collection('public_profiles').doc('alice').update({
        verified: true,
        updatedAt: nowTimestamp(),
      })
    );
  });

  it('AL RED LINE IDENTITY (12 collections): enforces zero self-forgery, immutable history, and SuperAdmin verification', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = testEnv.authenticatedContext('super_admin', {
      email: 'sdgenesis1@gmail.com',
      email_verified: true,
    }).firestore();
    const now = nowTimestamp();

    // 1. Unauthenticated read/write denied on identity_profiles
    await assertFails(anonDb.collection('identity_profiles').doc('alice').get());

    // 2. Owner CANNOT forge verified status or fake counts on initial identity_profiles creation
    await assertFails(
      aliceDb.collection('identity_profiles').doc('alice').set({
        userId: 'alice',
        identityNumber: 'ARL-ID-2026-ALICE',
        displayName: 'Alice',
        username: 'alice',
        avatarBase64: '',
        bio: 'Forged card',
        identityCreatedAt: now,
        accountVerified: true,
        personIdentityVerified: true,
        verifiedAchievementsCount: 10,
        titlesCount: 5,
        activeDomainsCount: 3,
        overallStatusCode: 'DISTINGUISHED_GLOBAL',
        overallStatusLabelAr: 'متميز عالمياً',
        overallStatusLabelEn: 'Distinguished Global',
        primaryTitleTextAr: 'بطل عالمي مزيف',
        primaryTitleTextEn: 'Fake World Champion',
        primaryTitleDomainId: 'gaming',
        showPrimaryTitleGlobally: true,
        qrVerificationHash: 'sha256:fake',
        createdAt: now,
        updatedAt: now,
      })
    );

    // 3. Owner CAN create authentic unverified INCOMPLETE identity card & update bio/visibility
    await assertSucceeds(
      aliceDb.collection('identity_profiles').doc('alice').set({
        userId: 'alice',
        identityNumber: 'ARL-ID-2026-ALICE',
        displayName: 'Alice',
        username: 'alice',
        avatarBase64: '',
        bio: 'Authentic multi-domain profile',
        identityCreatedAt: now,
        accountVerified: false,
        personIdentityVerified: false,
        verifiedAchievementsCount: 0,
        titlesCount: 0,
        activeDomainsCount: 0,
        overallStatusCode: 'INCOMPLETE',
        overallStatusLabelAr: 'غير مكتملة',
        overallStatusLabelEn: 'Incomplete',
        primaryTitleTextAr: '',
        primaryTitleTextEn: '',
        primaryTitleDomainId: '',
        showPrimaryTitleGlobally: true,
        qrVerificationHash: 'sha256:alice_authentic',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      aliceDb.collection('identity_profiles').doc('alice').update({
        bio: 'Updated authentic bio',
        showPrimaryTitleGlobally: false,
        updatedAt: nowTimestamp(),
      })
    );
    // Owner CANNOT mutate identityNumber or inflate counts via update
    await assertFails(
      aliceDb.collection('identity_profiles').doc('alice').update({
        verifiedAchievementsCount: 1,
        updatedAt: nowTimestamp(),
      })
    );

    // 4. Regular user CANNOT self-grant official titles, verified achievements, domain levels, awards, badges, or stats
    await assertFails(
      aliceDb.collection('domain_levels').doc('alice_gaming').set({
        levelId: 'alice_gaming',
        userId: 'alice',
        domainId: 'gaming',
        levelCode: 'GLOBAL_ACHIEVER',
        verifiedCount: 1,
        bestRank: 1,
        bestSpatialScope: 'WORLD',
        evidenceSummary: 'Self-claimed',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertFails(
      aliceDb.collection('achievement_titles').doc('title_fake_1').set({
        titleId: 'title_fake_1',
        userId: 'alice',
        domainId: 'gaming',
        achievementId: 'ach_1',
        rankingId: 'rank_gaming_2026',
        rankPosition: 1,
        labelAr: 'بطل العالم في الألعاب',
        labelEn: 'World Gaming Champion',
        periodType: 'GLOBAL',
        spatialScope: 'WORLD',
        spatialLabel: 'World',
        temporalLabel: '2026',
        earnedDateIso: '2026-10-01',
        approvingAuthority: 'Self',
        evidenceDocs: ['https://example.com/proof'],
        isCurrent: true,
        revoked: false,
        createdAt: now,
        updatedAt: now,
      })
    );

    // 5. Owner CAN submit a PENDING achievement claim & PENDING appeal, and append IDENTITY_CREATED history
    await assertSucceeds(
      aliceDb.collection('achievement_records').doc('rec_prog_1').set({
        recordId: 'rec_prog_1',
        userId: 'alice',
        domainId: 'programming',
        categoryId: 'cat_algorithms',
        titleAr: 'أفضل 10 مبرمجين في السودان',
        titleEn: 'Top 10 Programmers in Sudan',
        rankingId: 'rank_sd_prog_2026',
        claimedRank: 4,
        spatialScope: 'COUNTRY',
        spatialLabel: 'Sudan',
        temporalScope: 'YEAR',
        temporalLabel: '2026',
        evidenceUrls: ['https://icpc.global/cert/alice-2026'],
        independentSources: ['Sudan National Programming Federation'],
        status: 'PENDING',
        reviewerNote: '',
        createdAt: now,
        updatedAt: now,
      })
    );
    // Bob cannot read Alice's private pending claim
    await assertFails(bobDb.collection('achievement_records').doc('rec_prog_1').get());

    await assertSucceeds(
      aliceDb.collection('identity_verifications').doc('ver_appeal_1').set({
        verificationId: 'ver_appeal_1',
        userId: 'alice',
        layerType: 'PERSON_IDENTITY_VERIFICATION',
        caseKind: 'VERIFICATION_REQUEST',
        targetRecordId: 'rec_prog_1',
        domainId: 'programming',
        statement: 'Requesting official identity verification with national certificate.',
        evidenceDocs: ['https://registry.example.org/id/alice'],
        status: 'PENDING',
        decisionNote: '',
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertSucceeds(
      aliceDb.collection('identity_history').doc('hist_created_alice').set({
        eventId: 'hist_created_alice',
        userId: 'alice',
        domainId: '',
        eventType: 'IDENTITY_CREATED',
        summaryAr: 'تم إنشاء الهوية الرقمية',
        summaryEn: 'Digital identity created',
        relatedRecordId: 'ARL-ID-2026-ALICE',
        actorId: 'alice',
        createdAt: now,
      })
    );
    // History is strictly immutable (even SuperAdmin cannot update or delete!)
    await assertFails(
      adminDb.collection('identity_history').doc('hist_created_alice').delete()
    );

    // 6. SuperAdmin CAN create domains, categories, endorse verified achievements, titles, domain levels, awards, badges, and stats
    await assertSucceeds(
      adminDb.collection('identity_domains').doc('gaming').set({
        domainId: 'gaming',
        nameAr: 'الألعاب والرياضات الإلكترونية',
        nameEn: 'Esports & Gaming',
        descriptionAr: 'تصنيفات الألعاب التنافسية العالمية',
        descriptionEn: 'Competitive esports & global gaming rankings',
        iconKey: 'sports_esports',
        accentHex: '#EF4444',
        active: true,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('domain_categories').doc('cat_freefire').set({
        categoryId: 'cat_freefire',
        domainId: 'gaming',
        nameAr: 'فري فاير',
        nameEn: 'Free Fire',
        linkedClassificationId: 'cls_global_gaming',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('verified_achievements').doc('ver_ach_1').set({
        achievementId: 'ver_ach_1',
        userId: 'alice',
        domainId: 'gaming',
        categoryId: 'cat_freefire',
        titleAr: 'بطل العالم في Free Fire 2026',
        titleEn: 'World Champion in Free Fire 2026',
        rankingId: 'rank_ff_world_2026',
        rankPosition: 1,
        spatialScope: 'WORLD',
        spatialLabel: 'World',
        temporalScope: 'YEAR',
        temporalLabel: '2026',
        achievedDateIso: '2026-09-12',
        evidenceDocs: ['https://esports.alredline.org/proof/ff-2026'],
        independentSources: ['Global Esports Federation'],
        approvingAuthority: 'AL RED LINE Verification Council',
        reliabilityScore: 98,
        revoked: false,
        revocationReason: '',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('achievement_titles').doc('title_ff_world_2026').set({
        titleId: 'title_ff_world_2026',
        userId: 'alice',
        domainId: 'gaming',
        achievementId: 'ver_ach_1',
        rankingId: 'rank_ff_world_2026',
        rankPosition: 1,
        labelAr: 'بطل عالمي في Free Fire',
        labelEn: 'World Champion in Free Fire',
        periodType: 'GLOBAL',
        spatialScope: 'WORLD',
        spatialLabel: 'World',
        temporalLabel: '2026',
        earnedDateIso: '2026-09-12',
        approvingAuthority: 'AL RED LINE Verification Council',
        evidenceDocs: ['https://esports.alredline.org/proof/ff-2026'],
        isCurrent: true,
        revoked: false,
        createdAt: now,
        updatedAt: now,
      })
    );
    // Official titles and verified achievements CANNOT be deleted (must be archived as HISTORICAL or revoked=true)
    await assertFails(adminDb.collection('achievement_titles').doc('title_ff_world_2026').delete());
    await assertFails(adminDb.collection('verified_achievements').doc('ver_ach_1').delete());

    await assertSucceeds(
      adminDb.collection('domain_levels').doc('alice_gaming').set({
        levelId: 'alice_gaming',
        userId: 'alice',
        domainId: 'gaming',
        levelCode: 'GLOBAL_ACHIEVER',
        verifiedCount: 1,
        bestRank: 1,
        bestSpatialScope: 'WORLD',
        evidenceSummary: 'Rank #1 World in Free Fire 2026',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('ranking_awards').doc('award_ff_1').set({
        awardId: 'award_ff_1',
        userId: 'alice',
        domainId: 'gaming',
        rankingId: 'rank_ff_world_2026',
        rankingTitle: 'Global Free Fire Championship 2026',
        rankPosition: 1,
        spatialScope: 'WORLD',
        temporalLabel: '2026',
        generatedTitleId: 'title_ff_world_2026',
        awardedBy: 'AL RED LINE Verification Council',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('identity_badges').doc('badge_alice_gaming').set({
        badgeId: 'badge_alice_gaming',
        userId: 'alice',
        domainId: 'gaming',
        badgeCode: 'GLOBAL_ACHIEVER',
        labelAr: 'متميز عالمياً — الألعاب',
        labelEn: 'Global Achiever — Gaming',
        accentHex: '#EF4444',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      adminDb.collection('identity_domain_statistics').doc('stat_alice_gaming').set({
        statId: 'stat_alice_gaming',
        userId: 'alice',
        domainId: 'gaming',
        verifiedAchievementsCount: 1,
        currentTitlesCount: 1,
        historicalTitlesCount: 0,
        bestRank: 1,
        activeYearsCount: 1,
        averageReliability: 98,
        createdAt: now,
        updatedAt: now,
      })
    );
    // Any signed-in user (Bob) can inspect public verified titles and domain levels
    await assertSucceeds(bobDb.collection('achievement_titles').doc('title_ff_world_2026').get());
    await assertSucceeds(bobDb.collection('domain_levels').doc('alice_gaming').get());
  });

  it('Unified Central System & 7-Role RBAC: enforces least-privilege across all 7 admin roles, PUBLISHED-only rankings for users, immutable audit logs, and ZERO admin access to private messages', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const superAdminDb = getDb(
      testEnv.authenticatedContext('super_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );
    const sysAdminDb = getDb(
      testEnv.authenticatedContext('sys_uid', { email: 'sys@alredline.org', email_verified: true })
    );
    const rankAdminDb = getDb(
      testEnv.authenticatedContext('rank_uid', { email: 'rankings@alredline.org', email_verified: true })
    );
    const verAdminDb = getDb(
      testEnv.authenticatedContext('ver_uid', { email: 'verify@alredline.org', email_verified: true })
    );
    const modDb = getDb(
      testEnv.authenticatedContext('mod_uid', { email: 'mod@alredline.org', email_verified: true })
    );
    const supportDb = getDb(
      testEnv.authenticatedContext('sup_uid', { email: 'support@alredline.org', email_verified: true })
    );
    const analystDb = getDb(
      testEnv.authenticatedContext('ana_uid', { email: 'analyst@alredline.org', email_verified: true })
    );
    const now = nowTimestamp();

    // 1. Seed 7-role RBAC assignments in /admin_roles/{uid} strictly by SUPER_ADMIN
    const roleDoc = (uid, email, role) => ({
      userId: uid,
      email,
      displayName: role,
      role,
      active: true,
      assignedBy: 'sdgenesis1@gmail.com',
      notes: 'Official role assignment',
      createdAt: now,
      updatedAt: now,
    });

    // Regular user CANNOT write /admin_roles
    await assertFails(aliceDb.collection('admin_roles').doc('alice').set(roleDoc('alice', 'alice@example.com', 'SUPER_ADMIN')));

    await assertSucceeds(superAdminDb.collection('admin_roles').doc('sys_uid').set(roleDoc('sys_uid', 'sys@alredline.org', 'SYSTEM_ADMIN')));
    await assertSucceeds(superAdminDb.collection('admin_roles').doc('rank_uid').set(roleDoc('rank_uid', 'rankings@alredline.org', 'RANKING_ADMIN')));
    await assertSucceeds(superAdminDb.collection('admin_roles').doc('ver_uid').set(roleDoc('ver_uid', 'verify@alredline.org', 'VERIFICATION_ADMIN')));
    await assertSucceeds(superAdminDb.collection('admin_roles').doc('mod_uid').set(roleDoc('mod_uid', 'mod@alredline.org', 'CONTENT_MODERATOR')));
    await assertSucceeds(superAdminDb.collection('admin_roles').doc('sup_uid').set(roleDoc('sup_uid', 'support@alredline.org', 'USER_SUPPORT')));
    await assertSucceeds(superAdminDb.collection('admin_roles').doc('ana_uid').set(roleDoc('ana_uid', 'analyst@alredline.org', 'ANALYST')));

    // SYSTEM_ADMIN can read roles list, CANNOT promote someone to SUPER_ADMIN
    await assertSucceeds(sysAdminDb.collection('admin_roles').get());
    await assertFails(sysAdminDb.collection('admin_roles').doc('alice').set(roleDoc('alice', 'alice@example.com', 'SUPER_ADMIN')));
    // Staff can read own role document; regular user cannot list roles
    await assertSucceeds(rankAdminDb.collection('admin_roles').doc('rank_uid').get());
    await assertFails(aliceDb.collection('admin_roles').get());

    // 2. RANKING_ADMIN creates DRAFT ranking -> regular user DENIED -> RANKING_ADMIN publishes -> regular user READS!
    const draftRanking = {
      rankingId: 'rank_sd_dev_2026',
      titleAr: 'أفضل 100 مبرمج في السودان 2026',
      titleEn: 'Top 100 Programmers in Sudan 2026',
      descriptionAr: 'تصنيف رسمي معتمد للمبرمجين في السودان لعام 2026.',
      descriptionEn: 'Official verified ranking of programmers in Sudan for 2026.',
      domainId: 'programming',
      entityType: 'PERSON',
      spatialScope: 'COUNTRY',
      spatialRegion: 'Sudan',
      temporalScope: 'YEAR',
      temporalPeriod: '2026',
      capacityLimit: 100,
      status: 'DRAFT',
      entries: [{ rank: 1, entityId: 'ent_shadow', entityName: 'Shadow Player', score: 99.2 }],
      createdBy: 'rankings@alredline.org',
      approvedBy: '',
      publishedAt: null,
      createdAt: now,
      updatedAt: now,
    };

    await assertFails(aliceDb.collection('published_rankings').doc('rank_sd_dev_2026').set(draftRanking));
    await assertFails(verAdminDb.collection('published_rankings').doc('rank_sd_dev_2026').set(draftRanking));
    await assertFails(analystDb.collection('published_rankings').doc('rank_sd_dev_2026').set(draftRanking));
    await assertSucceeds(rankAdminDb.collection('published_rankings').doc('rank_sd_dev_2026').set(draftRanking));

    // Draft is hidden from regular users, visible to Ranking Admin and Analyst
    await assertFails(aliceDb.collection('published_rankings').doc('rank_sd_dev_2026').get());
    await assertSucceeds(analystDb.collection('published_rankings').doc('rank_sd_dev_2026').get());

    // RANKING_ADMIN publishes ranking -> regular user can now read PUBLISHED rankings!
    await assertSucceeds(
      rankAdminDb.collection('published_rankings').doc('rank_sd_dev_2026').update({
        status: 'PUBLISHED',
        approvedBy: 'rankings@alredline.org',
        publishedAt: nowTimestamp(),
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(aliceDb.collection('published_rankings').doc('rank_sd_dev_2026').get());
    const pubSnap = await assertSucceeds(
      aliceDb.collection('published_rankings').where('status', '==', 'PUBLISHED').get()
    );
    if (pubSnap.size !== 1) {
      throw new Error(`Expected 1 published ranking, got ${pubSnap.size}`);
    }

    // 3. Global Entities managed by RANKING_ADMIN, read-only for regular users
    const globalEntity = {
      entityId: 'ent_sd_univ_1',
      entityType: 'UNIVERSITY',
      domainId: 'science',
      nameAr: 'جامعة الخرطوم',
      nameEn: 'University of Khartoum',
      countryOrOriginAr: 'السودان · أفريقيا',
      countryOrOriginEn: 'Sudan · Africa',
      summaryAr: 'مؤسسة أكاديمية تاريخية موثّقة.',
      summaryEn: 'Verified historic academic institution.',
      avatarBase64: '',
      verified: true,
      active: true,
      linkedUserId: '',
      proofAuthority: 'Ministry of Higher Education',
      createdBy: 'rankings@alredline.org',
      createdAt: now,
      updatedAt: now,
    };
    await assertFails(aliceDb.collection('global_entities').doc('ent_sd_univ_1').set(globalEntity));
    await assertSucceeds(rankAdminDb.collection('global_entities').doc('ent_sd_univ_1').set(globalEntity));
    await assertSucceeds(aliceDb.collection('global_entities').doc('ent_sd_univ_1').get());

    // 4. VERIFICATION_ADMIN can endorse verified achievements & domain levels, CANNOT publish rankings or moderate posts
    await assertSucceeds(
      verAdminDb.collection('verified_achievements').doc('ver_ach_prog_1').set({
        achievementId: 'ver_ach_prog_1',
        userId: 'alice',
        domainId: 'programming',
        categoryId: 'cat_algorithms',
        titleAr: 'أفضل 10 مبرمجين في السودان 2026',
        titleEn: 'Top 10 Programmers in Sudan 2026',
        rankingId: 'rank_sd_dev_2026',
        rankPosition: 3,
        spatialScope: 'COUNTRY',
        spatialLabel: 'Sudan',
        temporalScope: 'YEAR',
        temporalLabel: '2026',
        achievedDateIso: '2026-11-20',
        evidenceDocs: ['https://icpc.global/proof/alice'],
        independentSources: ['Sudan Computing Council'],
        approvingAuthority: 'AL RED LINE Verification Council',
        reliabilityScore: 96,
        revoked: false,
        revocationReason: '',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      verAdminDb.collection('domain_levels').doc('alice_programming').set({
        levelId: 'alice_programming',
        userId: 'alice',
        domainId: 'programming',
        levelCode: 'NATIONAL_ACHIEVER',
        verifiedCount: 1,
        bestRank: 3,
        bestSpatialScope: 'COUNTRY',
        evidenceSummary: 'Rank #3 in Sudan Programming 2026',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertFails(verAdminDb.collection('system_config').doc('global').set({
      maintenanceMode: true,
      maintenanceMessageAr: 'x',
      maintenanceMessageEn: 'x',
      allowNewEntitySubmissions: false,
      allowAchievementSubmissions: false,
      allowGlobalSearch: false,
      disabledCategoryIds: [],
      bannerMessageAr: '',
      bannerMessageEn: '',
      bannerActive: false,
      updatedByEmail: 'verify@alredline.org',
      updatedAt: now,
    }));

    // 5. CONTENT_MODERATOR can review & resolve moderation_reports, CANNOT endorse achievements or read private chats!
    await assertSucceeds(
      bobDb.collection('moderation_reports').doc('rep_mod_1').set({
        reporterId: 'bob',
        reporterName: 'Bob',
        targetType: 'POST',
        targetId: 'post_99',
        targetOwnerId: 'alice',
        reasonCode: 'SPAM',
        details: 'Spam link',
        evidenceSnapshot: 'Buy now link',
        status: 'OPEN',
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(modDb.collection('moderation_reports').doc('rep_mod_1').get());
    await assertSucceeds(
      modDb.collection('moderation_reports').doc('rep_mod_1').update({
        status: 'RESOLVED',
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(modDb.collection('domain_levels').doc('bob_gaming').set({
      levelId: 'bob_gaming',
      userId: 'bob',
      domainId: 'gaming',
      levelCode: 'GLOBAL_ACHIEVER',
      verifiedCount: 1,
      bestRank: 1,
      bestSpatialScope: 'WORLD',
      evidenceSummary: 'Unauthorized',
      createdAt: now,
      updatedAt: now,
    }));

    // 6. STRICT PRIVATE MESSAGING PRIVACY: NOT EVEN SUPER_ADMIN, CONTENT_MODERATOR, OR USER_SUPPORT CAN READ PRIVATE CHATS!
    await assertSucceeds(
      aliceDb.collection('conversations').doc('conv_private_ab').set({
        conversationId: 'conv_private_ab',
        type: 'DIRECT',
        title: '',
        avatarBase64: '',
        participantIds: ['alice', 'bob'],
        adminIds: ['alice'],
        creatorId: 'alice',
        lastMessagePreview: 'Encrypted',
        lastMessageSenderId: 'alice',
        lastMessageType: 'TEXT',
        lastMessageAt: now,
        unreadByUser: { bob: 1 },
        pinnedByUserIds: [],
        archivedByUserIds: [],
        mutedByUserIds: [],
        typingUserIds: [],
        messageRequestPendingFor: [],
        encrypted: true,
        createdAt: now,
        updatedAt: now,
      })
    );
    await assertSucceeds(
      aliceDb.collection('conversations/conv_private_ab/messages').doc('msg_priv_1').set({
        conversationId: 'conv_private_ab',
        participantIds: ['alice', 'bob'],
        senderId: 'alice',
        senderName: 'Alice',
        type: 'TEXT',
        bodyCiphertext: 'enc:v1:topsecret',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: '',
        fileName: '',
        fileMimeType: '',
        mediaDurationSec: 0,
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        readByUserIds: ['alice'],
        edited: false,
        deleted: false,
        createdAt: now,
        updatedAt: now,
      })
    );
    // Participants Alice & Bob CAN read
    await assertSucceeds(bobDb.collection('conversations/conv_private_ab/messages').doc('msg_priv_1').get());
    // ALL Admin Staff (including SUPER_ADMIN, CONTENT_MODERATOR, USER_SUPPORT) DENIED routine private chat access!
    await assertFails(superAdminDb.collection('conversations').doc('conv_private_ab').get());
    await assertFails(superAdminDb.collection('conversations/conv_private_ab/messages').doc('msg_priv_1').get());
    await assertFails(modDb.collection('conversations/conv_private_ab/messages').doc('msg_priv_1').get());
    await assertFails(supportDb.collection('conversations/conv_private_ab/messages').doc('msg_priv_1').get());

    // 7. SYSTEM_HEALTH, DATABASE_BACKUPS & APPEND-ONLY ADMIN_AUDIT_LOGS
    await assertSucceeds(
      sysAdminDb.collection('system_health').doc('ranking_engine').set({
        serviceId: 'ranking_engine',
        serviceNameAr: 'محرك التصنيفات العالمية',
        serviceNameEn: 'Global Ranking Engine',
        status: 'OPERATIONAL',
        latencyMs: 24,
        uptimePercent: 99.98,
        activeJobsCount: 3,
        notes: 'Running independently of Admin Panel session.',
        updatedBy: 'sys@alredline.org',
        updatedAt: now,
      })
    );
    await assertSucceeds(analystDb.collection('system_health').doc('ranking_engine').get());
    await assertFails(aliceDb.collection('system_health').doc('ranking_engine').get());
    await assertFails(analystDb.collection('system_health').doc('ranking_engine').update({ status: 'DEGRADED', updatedAt: nowTimestamp() }));

    await assertSucceeds(
      sysAdminDb.collection('database_backups').doc('bkp_2026_11_27').set({
        backupId: 'bkp_2026_11_27',
        label: 'Nightly Full Snapshot',
        collectionsIncluded: ['published_rankings', 'global_entities', 'identity_profiles', 'verified_achievements'],
        recordCountEstimate: 4200,
        status: 'COMPLETED',
        triggeredBy: 'sys@alredline.org',
        createdAt: now,
      })
    );
    await assertFails(analystDb.collection('database_backups').doc('bkp_2026_11_27').get());
    await assertFails(superAdminDb.collection('database_backups').doc('bkp_2026_11_27').delete());

    await assertSucceeds(
      rankAdminDb.collection('admin_audit_logs').doc('log_pub_1').set({
        logId: 'log_pub_1',
        actorId: 'rank_uid',
        actorEmail: 'rankings@alredline.org',
        actorRole: 'RANKING_ADMIN',
        actionType: 'PUBLISH_RANKING',
        targetCollection: 'published_rankings',
        targetId: 'rank_sd_dev_2026',
        summaryAr: 'تم نشر تصنيف أفضل 100 مبرمج في السودان 2026.',
        summaryEn: 'Published Top 100 Programmers in Sudan 2026.',
        severity: 'INFO',
        createdAt: now,
      })
    );
    await assertSucceeds(analystDb.collection('admin_audit_logs').get());
    await assertFails(aliceDb.collection('admin_audit_logs').get());
    // Strictly immutable — even SUPER_ADMIN cannot update or delete audit logs!
    await assertFails(superAdminDb.collection('admin_audit_logs').doc('log_pub_1').delete());
    await assertFails(
      superAdminDb.collection('admin_audit_logs').doc('log_pub_1').update({ summaryEn: 'Tampered' })
    );
  });

  it('Real-Time Messaging Audit: parent-participant list queries succeed for participants, deny outsiders/admins, support 4-state SENT->DELIVERED->READ updates and 2048-char Firebase Storage URLs', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const charlieDb = getDb(testEnv.authenticatedContext('charlie', { email: 'charlie@example.com', email_verified: true }));
    const superAdminDb = getDb(
      testEnv.authenticatedContext('super_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const now = nowTimestamp();

    // Create direct conversation between Alice and Bob
    await assertSucceeds(
      aliceDb.collection('conversations').doc('conv_audit_ab').set({
        conversationId: 'conv_audit_ab',
        type: 'DIRECT',
        title: '',
        avatarBase64: '',
        participantIds: ['alice', 'bob'],
        adminIds: ['alice'],
        creatorId: 'alice',
        lastMessagePreview: 'Hello Bob',
        lastMessageSenderId: 'alice',
        lastMessageType: 'TEXT',
        lastMessageAt: now,
        unreadByUser: { bob: 1 },
        pinnedByUserIds: [],
        archivedByUserIds: [],
        mutedByUserIds: [],
        typingUserIds: [],
        messageRequestPendingFor: [],
        encrypted: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    const longStorageUrl =
      'https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0448585767.firebasestorage.app/o/chat_media%2Fconv_audit_ab%2Fmsg_1.mp4?alt=media&token=' +
      'a'.repeat(900);

    // Alice sends message with initial SENT status, deliveredToUserIds=['alice'], long Firebase Storage URL, and localFallbackPath
    await assertSucceeds(
      aliceDb.collection('conversations/conv_audit_ab/messages').doc('msg_audit_1').set({
        conversationId: 'conv_audit_ab',
        participantIds: ['alice', 'bob'],
        senderId: 'alice',
        senderName: 'Alice',
        type: 'VIDEO',
        bodyCiphertext: 'enc:v1:hello',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: longStorageUrl,
        localFallbackPath: '/data/user/0/com.aistudio.alredline.qxvzkm/files/alredline_media/chat/msg_audit_1.mp4',
        fileName: 'clip.mp4',
        fileMimeType: 'video/mp4',
        mediaDurationSec: 12,
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        deliveredToUserIds: ['alice'],
        readByUserIds: ['alice'],
        edited: false,
        deleted: false,
        createdAt: now,
        updatedAt: now,
      })
    );

    // Exact Kotlin repository list query: orderBy('createdAt', 'asc') WITHOUT whereArrayContains!
    const aliceList = await assertSucceeds(
      aliceDb.collection('conversations/conv_audit_ab/messages').orderBy('createdAt', 'asc').get()
    );
    const bobList = await assertSucceeds(
      bobDb.collection('conversations/conv_audit_ab/messages').orderBy('createdAt', 'asc').get()
    );
    if (aliceList.size !== 1 || bobList.size !== 1) {
      throw new Error(`Expected 1 message for Alice & Bob, got ${aliceList.size} / ${bobList.size}`);
    }

    // Outsider, Super Admin, and Unauthenticated users CANNOT list or read messages
    await assertFails(
      charlieDb.collection('conversations/conv_audit_ab/messages').orderBy('createdAt', 'asc').get()
    );
    await assertFails(
      superAdminDb.collection('conversations/conv_audit_ab/messages').orderBy('createdAt', 'asc').get()
    );
    await assertFails(
      anonDb.collection('conversations/conv_audit_ab/messages').orderBy('createdAt', 'asc').get()
    );

    // Bob marks message DELIVERED (real receipt upon sync)
    await assertSucceeds(
      bobDb.collection('conversations/conv_audit_ab/messages').doc('msg_audit_1').update({
        deliveryStatus: 'DELIVERED',
        deliveredToUserIds: ['alice', 'bob'],
        updatedAt: nowTimestamp(),
      })
    );

    // Bob opens chat and marks message READ
    await assertSucceeds(
      bobDb.collection('conversations/conv_audit_ab/messages').doc('msg_audit_1').update({
        deliveryStatus: 'READ',
        deliveredToUserIds: ['alice', 'bob'],
        readByUserIds: ['alice', 'bob'],
        updatedAt: nowTimestamp(),
      })
    );

    // Bob CANNOT tamper with Alice's message text
    await assertFails(
      bobDb.collection('conversations/conv_audit_ab/messages').doc('msg_audit_1').update({
        bodyCiphertext: 'tampered',
        updatedAt: nowTimestamp(),
      })
    );
  });

  it('Profile Family Tree (/user_family_trees/{userId}): enforces owner write isolation, signed-in direct get, no list, immutable createdAt, and bounded payloadJson', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const now = nowTimestamp();

    const validTree = {
      userId: 'alice',
      familyId: 'fam_al_red',
      familyNameAr: 'عائلة آل ريد',
      familyNameEn: 'Al Red Family',
      payloadJson: JSON.stringify({
        people: [{ id: 'p_father', name: 'والد أليس', gender: 'male' }],
        unions: [],
        friends: [],
        requests: [],
        places: [{ id: 'pl_city', kind: 'city', labelAr: 'الرياض', labelEn: 'Riyadh' }],
      }),
      createdAt: now,
      updatedAt: now,
    };

    // Unauthenticated denied
    await assertFails(anonDb.collection('user_family_trees').doc('alice').set(validTree));
    await assertFails(anonDb.collection('user_family_trees').doc('alice').get());

    // Owner create, direct get, update succeed
    const aliceRef = aliceDb.collection('user_family_trees').doc('alice');
    await assertSucceeds(aliceRef.set(validTree));
    await assertSucceeds(aliceRef.get());
    await assertSucceeds(
      aliceRef.update({
        familyNameAr: 'أسرة آل ريد المحدثة',
        updatedAt: nowTimestamp(),
      })
    );

    // Other signed-in user (Bob) CAN direct-get Alice's public family tree when visiting her profile
    await assertSucceeds(bobDb.collection('user_family_trees').doc('alice').get());
    // Collection list is strictly denied for everyone
    await assertFails(bobDb.collection('user_family_trees').get());
    await assertFails(aliceDb.collection('user_family_trees').get());
    // Bob CANNOT create, update, or delete Alice's tree
    await assertFails(
      bobDb.collection('user_family_trees').doc('alice').update({
        familyNameAr: 'مخترق',
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(bobDb.collection('user_family_trees').doc('alice').delete());

    // Owner CANNOT mutate immutable createdAt or userId
    await assertFails(
      aliceRef.update({
        createdAt: new Date(Date.now() - 120000),
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      aliceRef.update({
        userId: 'bob',
        updatedAt: nowTimestamp(),
      })
    );

    // Reject oversized payloadJson (> 250,000 chars) and ghost fields
    await assertFails(
      aliceDb.collection('user_family_trees').doc('alice').update({
        payloadJson: 'x'.repeat(250001),
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      aliceDb.collection('user_family_trees').doc('alice').update({
        extraGhostField: true,
        updatedAt: nowTimestamp(),
      })
    );

    // Owner delete succeeds
    await assertSucceeds(aliceRef.delete());
  });

  it('Unified Title Hearts (/title_hearts) & Table Hearts (/ranking_table_hearts): enforces auth, unique composite docId, no spoofing, no update, owner-only delete', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const now = nowTimestamp();

    const titleHeartId = 'rk_world_2026:1__alice';
    const validTitleHeart = {
      titleId: 'rk_world_2026:1',
      userId: 'alice',
      holderId: 'user_target_1',
      holderType: 'person',
      createdAt: now,
    };

    // Unauthenticated denied on both collections
    await assertFails(anonDb.collection('title_hearts').get());
    await assertFails(anonDb.collection('title_hearts').doc(titleHeartId).set(validTitleHeart));
    await assertFails(anonDb.collection('ranking_table_hearts').get());

    // Alice can create her own composite-key title heart and read collection
    const aliceTitleRef = aliceDb.collection('title_hearts').doc(titleHeartId);
    await assertSucceeds(aliceTitleRef.set(validTitleHeart));
    await assertSucceeds(aliceDb.collection('title_hearts').get());

    // Reject forged composite docId (attempting duplicate heart under different docId)
    await assertFails(
      aliceDb.collection('title_hearts').doc('rk_world_2026:1__alice_dup').set(validTitleHeart)
    );
    // Reject cross-user spoofing (Bob writing under Alice's uid)
    await assertFails(
      bobDb.collection('title_hearts').doc('rk_world_2026:1__alice').set(validTitleHeart)
    );
    // Reject updates (toggle is create/delete only)
    await assertFails(aliceTitleRef.update({ holderId: 'mutated' }));
    // Reject Bob deleting Alice's heart
    await assertFails(bobDb.collection('title_hearts').doc(titleHeartId).delete());
    // Reject future timestamp
    await assertFails(
      bobDb.collection('title_hearts').doc('rk_world_2026:1__bob').set({
        titleId: 'rk_world_2026:1',
        userId: 'bob',
        holderId: 'user_target_1',
        holderType: 'person',
        createdAt: new Date(Date.now() + 60000),
      })
    );
    // Alice can delete her own title heart
    await assertSucceeds(aliceTitleRef.delete());

    // Video title heart (holderType: 'video') succeeds; invalid holderType is rejected
    const videoTitleHeartId = 'vid_top_views_global:1__alice';
    const aliceVideoTitleRef = aliceDb.collection('title_hearts').doc(videoTitleHeartId);
    await assertSucceeds(
      aliceVideoTitleRef.set({
        titleId: 'vid_top_views_global:1',
        userId: 'alice',
        holderId: 'reel_123',
        holderType: 'video',
        createdAt: now,
      })
    );
    await assertFails(
      bobDb.collection('title_hearts').doc('vid_top_views_global:1__bob').set({
        titleId: 'vid_top_views_global:1',
        userId: 'bob',
        holderId: 'reel_123',
        holderType: 'bogus_type',
        createdAt: now,
      })
    );
    await assertSucceeds(aliceVideoTitleRef.delete());

    // Independent ranking_table_hearts collection
    const tableHeartId = 'rk_world_2026__alice';
    const validTableHeart = {
      rankingId: 'rk_world_2026',
      userId: 'alice',
      createdAt: now,
    };
    const aliceTableRef = aliceDb.collection('ranking_table_hearts').doc(tableHeartId);
    await assertSucceeds(aliceTableRef.set(validTableHeart));
    await assertSucceeds(bobDb.collection('ranking_table_hearts').get());
    await assertFails(
      aliceDb.collection('ranking_table_hearts').doc('wrong_key').set(validTableHeart)
    );
    await assertFails(aliceTableRef.update({ rankingId: 'other' }));
    await assertFails(bobDb.collection('ranking_table_hearts').doc(tableHeartId).delete());
    await assertSucceeds(aliceTableRef.delete());
  });

  it('Phase 0-B Direct Chat Fix: allows safe get when deterministic DM doc does not exist, creates with exact Kotlin payload, blocks self-chat & outsiders/admins', async () => {
    const anonDb = getDb(testEnv.unauthenticatedContext());
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const charlieDb = getDb(testEnv.authenticatedContext('charlie', { email: 'charlie@example.com', email_verified: true }));
    const superAdminDb = getDb(
      testEnv.authenticatedContext('super_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );
    const now = nowTimestamp();

    const dmId = 'dm_alice_bob';
    // 1. Unauthenticated get on non-existent DM fails
    await assertFails(anonDb.collection('conversations').doc(dmId).get());

    // 2. Signed-in participant checking deterministic DM BEFORE creation succeeds with exists === false (no resource == null crash!)
    const preSnap = await assertSucceeds(aliceDb.collection('conversations').doc(dmId).get());
    if (preSnap.exists) {
      throw new Error('Expected dm_alice_bob not to exist before creation');
    }

    // 3. Exact 20-field Kotlin FirestoreSocialRepository.createOrGetDirectConversation payload succeeds
    const kotlinDirectPayload = {
      conversationId: dmId,
      type: 'DIRECT',
      title: '',
      avatarBase64: '',
      participantIds: ['alice', 'bob'],
      adminIds: ['alice', 'bob'],
      creatorId: 'alice',
      lastMessagePreview: '',
      lastMessageSenderId: 'alice',
      lastMessageType: 'TEXT',
      lastMessageAt: now,
      unreadByUser: { alice: 0, bob: 0 },
      pinnedByUserIds: [],
      archivedByUserIds: [],
      mutedByUserIds: [],
      typingUserIds: [],
      messageRequestPendingFor: ['bob'],
      encrypted: true,
      createdAt: now,
      updatedAt: now,
    };
    await assertSucceeds(aliceDb.collection('conversations').doc(dmId).set(kotlinDirectPayload));

    // 4. Both Alice & Bob can read existing DM; recipient Bob can accept message request
    await assertSucceeds(aliceDb.collection('conversations').doc(dmId).get());
    await assertSucceeds(bobDb.collection('conversations').doc(dmId).get());
    await assertSucceeds(
      bobDb.collection('conversations').doc(dmId).update({
        messageRequestPendingFor: [],
        updatedAt: nowTimestamp(),
      })
    );

    // 5. Outsider (Charlie) & Super Admin are strictly denied reading existing DM or listing conversations
    await assertFails(charlieDb.collection('conversations').doc(dmId).get());
    await assertFails(superAdminDb.collection('conversations').doc(dmId).get());
    await assertFails(
      charlieDb.collection('conversations').where('participantIds', 'array-contains', 'alice').get()
    );

    // 6. Self-chat (single-participant DIRECT doc) is strictly rejected by Firestore rules
    await assertFails(
      aliceDb.collection('conversations').doc('dm_alice_alice').set({
        ...kotlinDirectPayload,
        conversationId: 'dm_alice_alice',
        participantIds: ['alice'],
        adminIds: ['alice'],
        unreadByUser: { alice: 0 },
        messageRequestPendingFor: [],
      })
    );
  });

  it('Two-Account E2E Messaging & Profile Repair: repairs legacy incomplete public_profiles, handles DM race/idempotency, sends/receives bidirectionally with dotted unreadByUser & receipts, and isolates outsiders', async () => {
    const aliceDb = getDb(testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }));
    const bobDb = getDb(testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }));
    const charlieDb = getDb(testEnv.authenticatedContext('charlie', { email: 'charlie@example.com', email_verified: true }));
    const superAdminDb = getDb(
      testEnv.authenticatedContext('super_uid', { email: 'sdgenesis1@gmail.com', email_verified: true })
    );
    const now = nowTimestamp();

    const makeProfile = (uid, name) => ({
      userId: uid,
      displayName: name,
      username: uid,
      realName: '',
      showRealName: false,
      bio: 'AL RED LINE Member',
      avatarBase64: '',
      coverBase64: '',
      verified: false,
      verifiedLabel: '',
      privateAccount: false,
      online: true,
      lastSeenAt: now,
      linkedEntityId: '',
      topAchievementSummary: '',
      topRankingSummary: '',
      showTitlesInPosts: true,
      showTitlesInStories: true,
      pinnedTitleIds: [],
      closeFollowerIds: [],
      interestCategories: [],
      privacyWhoCanMessage: 'EVERYONE',
      privacyOnlineStatus: 'EVERYONE',
      privacyLastSeen: 'EVERYONE',
      privacyGroupAdd: 'EVERYONE',
      allowMessageRequests: true,
      blockedUserIds: [],
      savedPostIds: [],
      savedVideoIds: [],
      followedEntityIds: [],
      notificationMutedTypes: [],
      createdAt: now,
      updatedAt: now,
    });

    // 1. Seed a legacy incomplete public_profiles/alice doc missing userId, createdAt, and verified
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = getDb(ctx);
      await adminDb.collection('public_profiles').doc('alice').set({
        displayName: 'Legacy Alice',
        username: 'alice',
        bio: 'Legacy bio',
        updatedAt: now,
      });
    });

    // Outsider Bob CANNOT hijack or write Alice's incomplete profile
    await assertFails(
      bobDb.collection('public_profiles').doc('alice').set(makeProfile('alice', 'Hijacked'), { merge: true })
    );

    // Owner Alice CANNOT self-verify while repairing
    await assertFails(
      aliceDb.collection('public_profiles').doc('alice').set(
        { ...makeProfile('alice', 'Alice'), verified: true },
        { merge: true }
      )
    );

    // Owner Alice CAN safely repair missing userId, createdAt, and verified=false via merge!
    await assertSucceeds(
      aliceDb.collection('public_profiles').doc('alice').set(makeProfile('alice', 'Alice'), { merge: true })
    );
    await assertSucceeds(bobDb.collection('public_profiles').doc('bob').set(makeProfile('bob', 'Bob')));

    // Once repaired, createdAt and verified remain immutable to Alice on subsequent updates
    await assertFails(
      aliceDb.collection('public_profiles').doc('alice').update({
        createdAt: new Date(Date.now() - 120000),
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      aliceDb.collection('public_profiles').doc('alice').update({
        verified: true,
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      aliceDb.collection('public_profiles').doc('alice').update({
        online: false,
        updatedAt: nowTimestamp(),
      })
    );

    // Bob can read Alice's repaired public profile cleanly
    const aliceSnapForBob = await assertSucceeds(bobDb.collection('public_profiles').doc('alice').get());
    if (!aliceSnapForBob.exists || aliceSnapForBob.data().displayName !== 'Alice') {
      throw new Error('Expected Bob to read repaired Alice profile');
    }

    // 2. Deterministic DM creation + simultaneous/idempotent check by Bob
    const dmId = 'dm_alice_bob';
    const preCheck = await assertSucceeds(aliceDb.collection('conversations').doc(dmId).get());
    if (preCheck.exists) {
      throw new Error('Expected dm_alice_bob to be absent initially');
    }

    await assertSucceeds(
      aliceDb.collection('conversations').doc(dmId).set({
        conversationId: dmId,
        type: 'DIRECT',
        title: '',
        avatarBase64: '',
        participantIds: ['alice', 'bob'],
        adminIds: ['alice', 'bob'],
        creatorId: 'alice',
        lastMessagePreview: '',
        lastMessageSenderId: 'alice',
        lastMessageType: 'TEXT',
        lastMessageAt: now,
        unreadByUser: { alice: 0, bob: 0 },
        pinnedByUserIds: [],
        archivedByUserIds: [],
        mutedByUserIds: [],
        typingUserIds: [],
        messageRequestPendingFor: ['bob'],
        encrypted: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    // Bob simultaneously checks deterministic DM -> sees existing doc and opens it directly
    const bobCheck = await assertSucceeds(bobDb.collection('conversations').doc(dmId).get());
    if (!bobCheck.exists || bobCheck.data().conversationId !== dmId) {
      throw new Error('Expected Bob to resolve existing deterministic DM');
    }

    // 3. Bidirectional messaging: Alice -> Bob, then Bob -> Alice
    const msg1Time = new Date(Date.now() - 5000);
    await assertSucceeds(
      aliceDb.collection(`conversations/${dmId}/messages`).doc('msg_e2e_1').set({
        conversationId: dmId,
        participantIds: ['alice', 'bob'],
        senderId: 'alice',
        senderName: 'Alice',
        type: 'TEXT',
        bodyCiphertext: 'enc:v1:alice_hello_bob',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: '',
        localFallbackPath: '',
        fileName: '',
        fileMimeType: '',
        mediaDurationSec: 0,
        stickerId: '',
        latitude: null,
        longitude: null,
        locationLabel: '',
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        deliveredToUserIds: ['alice'],
        readByUserIds: ['alice'],
        edited: false,
        deleted: false,
        createdAt: msg1Time,
        updatedAt: msg1Time,
      })
    );

    // Exact Kotlin dotted unreadByUser update from Alice
    await assertSucceeds(
      aliceDb.collection('conversations').doc(dmId).update({
        lastMessagePreview: 'enc:v1:alice_hello_bob',
        lastMessageSenderId: 'alice',
        lastMessageType: 'TEXT',
        lastMessageAt: msg1Time,
        'unreadByUser.alice': 0,
        'unreadByUser.bob': 1,
        updatedAt: nowTimestamp(),
      })
    );

    // Bob queries conversations list + messages list -> sees Alice's message
    const bobConvs = await assertSucceeds(
      bobDb.collection('conversations').where('participantIds', 'array-contains', 'bob').get()
    );
    if (bobConvs.size !== 1 || bobConvs.docs[0].data().unreadByUser.bob !== 1) {
      throw new Error('Expected Bob to see 1 conversation with unreadByUser.bob === 1');
    }
    const bobMsgs1 = await assertSucceeds(
      bobDb.collection(`conversations/${dmId}/messages`).orderBy('createdAt', 'asc').get()
    );
    if (bobMsgs1.size !== 1 || bobMsgs1.docs[0].data().bodyCiphertext !== 'enc:v1:alice_hello_bob') {
      throw new Error('Expected Bob to see Alice message');
    }

    // Bob marks msg_e2e_1 DELIVERED -> READ and resets his own unread counter
    await assertSucceeds(
      bobDb.collection(`conversations/${dmId}/messages`).doc('msg_e2e_1').update({
        deliveryStatus: 'DELIVERED',
        deliveredToUserIds: ['alice', 'bob'],
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      bobDb.collection(`conversations/${dmId}/messages`).doc('msg_e2e_1').update({
        deliveryStatus: 'READ',
        deliveredToUserIds: ['alice', 'bob'],
        readByUserIds: ['alice', 'bob'],
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      bobDb.collection('conversations').doc(dmId).update({
        'unreadByUser.bob': 0,
        updatedAt: nowTimestamp(),
      })
    );

    // Bob replies to Alice
    const msg2Time = new Date(Date.now() - 2000);
    await assertSucceeds(
      bobDb.collection(`conversations/${dmId}/messages`).doc('msg_e2e_2').set({
        conversationId: dmId,
        participantIds: ['alice', 'bob'],
        senderId: 'bob',
        senderName: 'Bob',
        type: 'TEXT',
        bodyCiphertext: 'enc:v1:bob_reply_alice',
        encrypted: true,
        mediaBase64: '',
        mediaUrl: '',
        localFallbackPath: '',
        fileName: '',
        fileMimeType: '',
        mediaDurationSec: 0,
        stickerId: '',
        latitude: null,
        longitude: null,
        locationLabel: '',
        replyToMessageId: '',
        replyToPreview: '',
        forwardedFromName: '',
        deliveryStatus: 'SENT',
        deliveredToUserIds: ['bob'],
        readByUserIds: ['bob'],
        edited: false,
        deleted: false,
        createdAt: msg2Time,
        updatedAt: msg2Time,
      })
    );
    await assertSucceeds(
      bobDb.collection('conversations').doc(dmId).update({
        lastMessagePreview: 'enc:v1:bob_reply_alice',
        lastMessageSenderId: 'bob',
        lastMessageType: 'TEXT',
        lastMessageAt: msg2Time,
        'unreadByUser.bob': 0,
        'unreadByUser.alice': 1,
        updatedAt: nowTimestamp(),
      })
    );

    // Both Alice and Bob list messages in chronological order [msg_e2e_1, msg_e2e_2]
    const aliceMsgs = await assertSucceeds(
      aliceDb.collection(`conversations/${dmId}/messages`).orderBy('createdAt', 'asc').get()
    );
    if (
      aliceMsgs.size !== 2 ||
      aliceMsgs.docs[0].id !== 'msg_e2e_1' ||
      aliceMsgs.docs[1].id !== 'msg_e2e_2' ||
      aliceMsgs.docs[0].data().deliveryStatus !== 'READ'
    ) {
      throw new Error('Expected Alice to see both messages in chronological order with READ status on msg_e2e_1');
    }

    // Outsider Charlie & SuperAdmin strictly denied reading the conversation or messages
    await assertFails(charlieDb.collection('conversations').doc(dmId).get());
    await assertFails(charlieDb.collection(`conversations/${dmId}/messages`).orderBy('createdAt', 'asc').get());
    await assertFails(superAdminDb.collection('conversations').doc(dmId).get());
    await assertFails(superAdminDb.collection(`conversations/${dmId}/messages`).orderBy('createdAt', 'asc').get());
  });
});




