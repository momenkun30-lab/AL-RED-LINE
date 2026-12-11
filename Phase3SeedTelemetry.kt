package com.example.data

import com.example.engine.ClassifiedEntityEntry
import com.example.engine.EngineDate
import com.example.engine.GeoCoordinate
import com.example.engine.IntegrityTelemetry
import com.example.model.BiText
import com.example.model.EntityType

/**
 * Domain-specific weighted merit metrics and anti-manipulation telemetry
 * powering Phase 3's Global Rankings Engine in the live Android UI.
 * Note: Popularity/followers are never scored; verified criteria govern all rankings.
 */
object Phase3SeedTelemetry {

    val entityMetrics: Map<String, Map<String, Double>> = mapOf(
        // Doctors (experience, achievements, specialization, research, awards, verifications)
        "ent_dr_tarig_khartoum" to mapOf(
            "experience" to 97.0,
            "achievements" to 96.5,
            "specialization" to 96.0,
            "research" to 97.5,
            "awards" to 94.0,
            "verifications" to 98.0
        ),
        "ent_dr_salma_khartoum" to mapOf(
            "experience" to 93.0,
            "achievements" to 95.0,
            "specialization" to 96.0,
            "research" to 95.5,
            "awards" to 92.0,
            "verifications" to 96.0
        ),
        "ent_dr_khalid_omdurman" to mapOf(
            "experience" to 94.0,
            "achievements" to 92.5,
            "specialization" to 93.0,
            "research" to 89.5,
            "awards" to 91.0,
            "verifications" to 95.0
        ),
        "ent_dr_amina_wadmadani" to mapOf(
            "experience" to 91.5,
            "achievements" to 93.5,
            "specialization" to 94.5,
            "research" to 95.0,
            "awards" to 91.5,
            "verifications" to 94.0
        ),
        "ent_dr_magdi_cairo" to mapOf(
            "experience" to 99.0,
            "achievements" to 98.0,
            "specialization" to 97.5,
            "research" to 98.5,
            "awards" to 96.5,
            "verifications" to 98.0
        ),
        "ent_dr_helena_london" to mapOf(
            "experience" to 98.0,
            "achievements" to 98.5,
            "specialization" to 99.0,
            "research" to 99.5,
            "awards" to 98.0,
            "verifications" to 98.5
        ),

        // Esports / Games (titles, win_rate, accuracy, integrity)
        "ent_alex_falco" to mapOf("titles" to 99.5, "win_rate" to 99.0, "accuracy" to 99.5, "integrity" to 99.5),
        "ent_marcus_red" to mapOf("titles" to 95.5, "win_rate" to 96.5, "accuracy" to 98.5, "integrity" to 97.0),
        "ent_elena_nova" to mapOf("titles" to 92.5, "win_rate" to 97.5, "accuracy" to 92.5, "integrity" to 95.0),
        "ent_tareq_zain" to mapOf("titles" to 91.0, "win_rate" to 91.5, "accuracy" to 92.0, "integrity" to 92.5),
        "ent_lucas_kane" to mapOf("titles" to 88.0, "win_rate" to 89.0, "accuracy" to 92.0, "integrity" to 89.5),
        "ent_sofia_art" to mapOf("titles" to 87.0, "win_rate" to 89.5, "accuracy" to 87.5, "integrity" to 89.0),
        "ent_viktor_2027" to mapOf("titles" to 94.0, "win_rate" to 96.5, "accuracy" to 96.0, "integrity" to 96.0),

        // Schools (academic_results, teaching_quality, awards, achievements, accreditations)
        "ent_zitouna_academy" to mapOf("academic_results" to 99.5, "teaching_quality" to 99.5, "awards" to 99.5, "achievements" to 100.0, "accreditations" to 99.5),
        "ent_sadiki_college" to mapOf("academic_results" to 99.0, "teaching_quality" to 99.0, "awards" to 99.0, "achievements" to 99.5, "accreditations" to 99.0),
        "ent_pioneer_sfax" to mapOf("academic_results" to 98.0, "teaching_quality" to 96.5, "awards" to 96.0, "achievements" to 95.5, "accreditations" to 95.5),
        "ent_lumina_academy" to mapOf("academic_results" to 98.0, "teaching_quality" to 97.5, "awards" to 97.5, "achievements" to 97.0, "accreditations" to 97.0),

        // Companies (innovation, performance, achievements, product_quality, economic_impact)
        "ent_technova_corp" to mapOf("innovation" to 99.5, "performance" to 98.5, "achievements" to 98.0, "product_quality" to 99.0, "economic_impact" to 98.0),
        "ent_aether_robotics" to mapOf("innovation" to 98.0, "performance" to 97.5, "achievements" to 97.0, "product_quality" to 98.0, "economic_impact" to 96.5),
        "ent_helios_quantum" to mapOf("innovation" to 98.5, "performance" to 96.0, "achievements" to 96.5, "product_quality" to 96.5, "economic_impact" to 96.5),

        // Cars, Phones, Products (specifications, quality, performance, innovation, reliability)
        "ent_apex_gt" to mapOf("specifications" to 98.0, "quality" to 97.5, "performance" to 99.5, "innovation" to 97.5, "reliability" to 96.5),
        "ent_obsidian_phone" to mapOf("specifications" to 97.0, "quality" to 96.5, "performance" to 96.5, "innovation" to 96.0, "reliability" to 96.0),
        "ent_novacore_q9" to mapOf("specifications" to 99.0, "quality" to 98.5, "performance" to 99.0, "innovation" to 98.5, "reliability" to 97.0),
        "ent_heliocell_2028" to mapOf("specifications" to 98.0, "quality" to 97.0, "performance" to 97.5, "innovation" to 98.5, "reliability" to 95.5),

        // Hospitals (surgical_safety, research, technology, accreditations)
        "ent_zenith_hospital" to mapOf("surgical_safety" to 99.0, "research" to 97.5, "technology" to 98.0, "accreditations" to 98.0),

        // People (impact, innovation, achievements, verifications)
        "ent_saad_siddiq" to mapOf("impact" to 100.0, "innovation" to 99.8, "achievements" to 99.6, "verifications" to 99.8),
        "ent_lina_k" to mapOf("impact" to 97.5, "innovation" to 98.5, "achievements" to 97.0, "verifications" to 97.5),
        "ent_omar_f" to mapOf("impact" to 96.0, "innovation" to 96.5, "achievements" to 95.5, "verifications" to 95.5)
    )

    /**
     * Suspicious submissions intercepted automatically by AntiManipulationGuard.
     * Quarantined out of live standings and routed to Admin Control Center for audit.
     */
    val suspiciousDemoEntries: List<ClassifiedEntityEntry> = listOf(
        ClassifiedEntityEntry(
            entityId = "ent_dr_suspect_bot",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 99.9,
            eventDate = EngineDate(2026, 11, 24),
            explicitProjected = false,
            displayName = BiText("عيادة غير موثقة — تقييمات آلية (الخرطوم)", "Unverified Clinic — Bot Surge (Khartoum)"),
            record = null
        ),
        ClassifiedEntityEntry(
            entityId = "ent_dr_tarig_dup",
            categoryId = "doctors",
            entityType = EntityType.PERSON,
            classificationIds = setOf("cls_doctors_excellence"),
            geoNodeId = "city:sd:khartoum",
            coordinate = GeoCoordinate(15.5007, 32.5599),
            score = 96.4,
            eventDate = EngineDate(2026, 11, 18),
            explicitProjected = false,
            displayName = BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"),
            record = null
        ),
        ClassifiedEntityEntry(
            entityId = "ent_ff_tamper_eu",
            categoryId = "games",
            entityType = EntityType.GAME_PLAYER,
            classificationIds = setOf("cls_free_fire_players"),
            geoNodeId = "city:de:berlin",
            coordinate = GeoCoordinate(52.5200, 13.4050),
            score = 99.8,
            eventDate = EngineDate(2026, 11, 24),
            explicitProjected = false,
            displayName = BiText("لاعب مريب — تلاعب نقاط (أوروبا)", "ShadowBot99 — Score Tamper (EU)"),
            record = null
        )
    )

    val integrityTelemetry: Map<String, IntegrityTelemetry> = mapOf(
        "ent_dr_suspect_bot" to IntegrityTelemetry(
            entityId = "ent_dr_suspect_bot",
            submittedByAccountId = "acc_bot_8821",
            accountAgeDays = 1,
            accountVerified = false,
            recentRatingVelocityPerMin = 240,
            ratingSpikeRatio = 8.4,
            verifiedProofHash = "",
            claimedAchievementVerified = false
        ),
        "ent_dr_tarig_dup" to IntegrityTelemetry(
            entityId = "ent_dr_tarig_dup",
            submittedByAccountId = "acc_dup_09",
            accountAgeDays = 40,
            accountVerified = true,
            recentRatingVelocityPerMin = 6,
            ratingSpikeRatio = 1.1,
            verifiedProofHash = "SHA256-DUP-992",
            claimedAchievementVerified = true
        ),
        "ent_ff_tamper_eu" to IntegrityTelemetry(
            entityId = "ent_ff_tamper_eu",
            submittedByAccountId = "acc_spoof_41",
            accountAgeDays = 2,
            accountVerified = false,
            recentRatingVelocityPerMin = 185,
            ratingSpikeRatio = 6.2,
            verifiedProofHash = "",
            previousRecordedScore = 62.0,
            reportedScore = 99.8,
            claimedAchievementVerified = false
        )
    )
}
