package com.example.engine

import com.example.model.BiText
import com.example.model.SpatialLevel

enum class GeoTier(val levelOrder: Int, val label: BiText) {
    CITY(1, BiText("المدينة", "City")),
    STATE(2, BiText("الولاية / المحافظة", "State / Province")),
    COUNTRY(3, BiText("الدولة", "Country")),
    CONTINENT(4, BiText("القارة", "Continent")),
    QUADRANT(5, BiText("الربع الجغرافي", "Geographic Quadrant")),
    HEMISPHERE(6, BiText("نصف الكرة", "Hemisphere")),
    WORLD(7, BiText("العالم", "World"))
}

data class GeoCoordinate(
    val latitude: Double,
    val longitude: Double
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be within [-90, 90], got $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be within [-180, 180], got $longitude" }
    }
}

data class GeoBoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    init {
        require(minLat <= maxLat) { "minLat ($minLat) must be <= maxLat ($maxLat)" }
        require(minLon <= maxLon) { "minLon ($minLon) must be <= maxLon ($maxLon)" }
    }

    fun contains(coord: GeoCoordinate): Boolean {
        return coord.latitude in minLat..maxLat && coord.longitude in minLon..maxLon
    }
}

data class GeoNode(
    val id: String,
    val tier: GeoTier,
    val isoCode: String,
    val name: BiText,
    val parentId: String?,
    val center: GeoCoordinate,
    val bounds: GeoBoundingBox
)

/**
 * Hierarchical Geographic Engine supporting exact ID-based, coordinate-based,
 * and bounding-box verified containment across:
 * City -> State/Province -> Country -> Continent -> Geographic Quadrant -> Hemisphere -> World.
 */
class SpatialEngine(
    initialNodes: List<GeoNode> = DefaultGeoCatalog.nodes
) {
    private val nodesById: MutableMap<String, GeoNode> = linkedMapOf()

    init {
        initialNodes.forEach { registerNode(it) }
    }

    fun registerNode(node: GeoNode) {
        require(node.bounds.contains(node.center)) {
            "GeoNode ${node.id} center ${node.center} must lie inside its own bounds ${node.bounds}"
        }
        nodesById[node.id] = node
    }

    fun getNode(id: String): GeoNode? = nodesById[id]

    fun allNodes(): List<GeoNode> = nodesById.values.toList()

    fun nodesByTier(tier: GeoTier): List<GeoNode> = nodesById.values.filter { it.tier == tier }

    /**
     * Derives the geographic quadrant from verified latitude & longitude.
     */
    fun deriveQuadrantId(coord: GeoCoordinate): String = when {
        coord.latitude >= 0.0 && coord.longitude >= 0.0 -> QUAD_NE
        coord.latitude >= 0.0 && coord.longitude < 0.0 -> QUAD_NW
        coord.latitude < 0.0 && coord.longitude >= 0.0 -> QUAD_SE
        else -> QUAD_SW
    }

    /**
     * Derives the hemisphere (Eastern vs Western) from verified longitude.
     */
    fun deriveHemisphereId(coord: GeoCoordinate): String =
        if (coord.longitude >= 0.0) HEMI_EAST else HEMI_WEST

    /**
     * Walks the strict parent chain from a geographic node up to [WORLD_ID].
     * Guards against cycles.
     */
    fun ancestryPath(geoNodeId: String): List<GeoNode> {
        val result = mutableListOf<GeoNode>()
        val visited = hashSetOf<String>()
        var current = nodesById[geoNodeId]
        while (current != null && visited.add(current.id)) {
            result.add(current)
            current = current.parentId?.let { nodesById[it] }
        }
        return result
    }

    /**
     * Validates that a geographic node forms a sound, cycle-free chain to WORLD
     * and that its coordinates fall within every administrative ancestor's bounding box.
     */
    fun validateNodeHierarchy(geoNodeId: String): Boolean {
        val start = nodesById[geoNodeId] ?: return false
        val chain = ancestryPath(geoNodeId)
        if (chain.lastOrNull()?.id != WORLD_ID) return false
        for (i in 0 until chain.lastIndex) {
            if (chain[i].tier.levelOrder >= chain[i + 1].tier.levelOrder) return false
        }
        return chain.all { ancestor -> ancestor.bounds.contains(start.center) }
    }

    /**
     * Returns the full ordered multi-level spatial scope chain for an entity's
     * location: City -> State -> Country -> Continent -> Quadrant -> Hemisphere -> World.
     */
    fun fullScopeChain(geoNodeId: String, coordinate: GeoCoordinate): List<GeoNode> {
        val baseAncestry = ancestryPath(geoNodeId)
        val nonWorld = baseAncestry.filter { it.tier != GeoTier.WORLD }
        val quadrantNode = nodesById[deriveQuadrantId(coordinate)]
        val hemisphereNode = nodesById[deriveHemisphereId(coordinate)]
        val worldNode = nodesById[WORLD_ID]

        val combined = buildList {
            addAll(nonWorld)
            if (quadrantNode != null) add(quadrantNode)
            if (hemisphereNode != null) add(hemisphereNode)
            if (worldNode != null) add(worldNode)
        }
        return combined.distinctBy { it.id }.sortedBy { it.tier.levelOrder }
    }

    /**
     * Dual-verified spatial containment: checks BOTH hierarchical ancestry/coordinate derivation
     * AND geographic bounding box containment for the target scope.
     */
    fun isLocationInScope(
        geoNodeId: String,
        coordinate: GeoCoordinate,
        targetScopeId: String
    ): Boolean {
        val target = nodesById[targetScopeId] ?: return false
        if (target.id == WORLD_ID) {
            return target.bounds.contains(coordinate)
        }
        return when (target.tier) {
            GeoTier.QUADRANT -> deriveQuadrantId(coordinate) == target.id && target.bounds.contains(coordinate)
            GeoTier.HEMISPHERE -> deriveHemisphereId(coordinate) == target.id && target.bounds.contains(coordinate)
            else -> {
                val isAncestor = ancestryPath(geoNodeId).any { it.id == target.id }
                isAncestor && target.bounds.contains(coordinate)
            }
        }
    }

    /**
     * Maps existing UI [SpatialLevel] + selected region label to a canonical [GeoNode.id].
     */
    fun resolveUiScopeId(level: SpatialLevel, regionLabel: BiText): String {
        val en = regionLabel.en.lowercase()
        val ar = regionLabel.ar
        return when (level) {
            SpatialLevel.WORLD -> WORLD_ID
            SpatialLevel.QUAD_NE -> QUAD_NE
            SpatialLevel.QUAD_NW -> QUAD_NW
            SpatialLevel.QUAD_SE -> QUAD_SE
            SpatialLevel.QUAD_SW -> QUAD_SW
            SpatialLevel.HEMI_EAST -> HEMI_EAST
            SpatialLevel.HEMI_WEST -> HEMI_WEST
            SpatialLevel.CONTINENT -> when {
                "europe" in en || "أوروبا" in ar -> "continent:eu"
                "africa" in en || "أفريقيا" in ar -> "continent:af"
                "asia" in en || "آسيا" in ar -> "continent:as"
                "north america" in en || "أمريكا الشمالية" in ar -> "continent:na"
                "south america" in en || "أمريكا الجنوبية" in ar -> "continent:sa"
                else -> "continent:eu"
            }
            SpatialLevel.COUNTRY -> when {
                "sudan" in en || "السودان" in ar -> "country:sd"
                "egypt" in en || "مصر" in ar -> "country:eg"
                "tunisia" in en || "تونس" in ar -> "country:tn"
                "france" in en || "فرنسا" in ar -> "country:fr"
                "germany" in en || "ألمانيا" in ar -> "country:de"
                "saudi" in en || "السعودية" in ar -> "country:sa"
                "japan" in en || "اليابان" in ar -> "country:jp"
                "united kingdom" in en || "المملكة المتحدة" in ar -> "country:gb"
                "switzerland" in en || "سويسرا" in ar -> "country:ch"
                "korea" in en || "كوريا" in ar -> "country:kr"
                "united states" in en || "الولايات المتحدة" in ar -> "country:us"
                else -> "country:fr"
            }
            SpatialLevel.STATE -> when {
                "khartoum" in en || "الخرطوم" in ar -> "state:sd:kh"
                "tunis" in en || "تونس" in ar -> "state:tn:tunis"
                "france" in en || "إيل دو فرانس" in ar -> "state:fr:idf"
                "california" in en || "كاليفورنيا" in ar -> "state:us:ca"
                "bavaria" in en || "بافاريا" in ar -> "state:de:by"
                "riyadh" in en || "الرياض" in ar -> "state:sa:ry"
                else -> "state:fr:idf"
            }
            SpatialLevel.CITY -> when {
                "khartoum" in en || "الخرطوم" in ar -> "city:sd:khartoum"
                "omdurman" in en || "أم درمان" in ar -> "city:sd:omdurman"
                "cairo" in en || "القاهرة" in ar -> "city:eg:cairo"
                "tunis" in en || "تونس" in ar -> "city:tn:tunis"
                "paris" in en || "باريس" in ar -> "city:fr:paris"
                "riyadh" in en || "الرياض" in ar -> "city:sa:riyadh"
                "tokyo" in en || "طوكيو" in ar -> "city:jp:tokyo"
                "istanbul" in en || "إسطنبول" in ar -> "city:tr:istanbul"
                "london" in en || "لندن" in ar -> "city:gb:london"
                "zurich" in en || "زيورخ" in ar -> "city:ch:zurich"
                else -> "city:fr:paris"
            }
        }
    }

    companion object {
        const val WORLD_ID = "world"
        const val HEMI_EAST = "hemi:east"
        const val HEMI_WEST = "hemi:west"
        const val QUAD_NE = "quad:ne"
        const val QUAD_NW = "quad:nw"
        const val QUAD_SE = "quad:se"
        const val QUAD_SW = "quad:sw"
    }
}

object DefaultGeoCatalog {
    val nodes: List<GeoNode> = listOf(
        // World
        GeoNode(
            id = SpatialEngine.WORLD_ID,
            tier = GeoTier.WORLD,
            isoCode = "GLOBAL",
            name = BiText("العالم", "World"),
            parentId = null,
            center = GeoCoordinate(0.0, 0.0),
            bounds = GeoBoundingBox(-90.0, 90.0, -180.0, 180.0)
        ),
        // Hemispheres
        GeoNode(
            id = SpatialEngine.HEMI_EAST,
            tier = GeoTier.HEMISPHERE,
            isoCode = "HEMI-E",
            name = BiText("النصف الشرقي", "Eastern Hemisphere"),
            parentId = SpatialEngine.WORLD_ID,
            center = GeoCoordinate(0.0, 90.0),
            bounds = GeoBoundingBox(-90.0, 90.0, 0.0, 180.0)
        ),
        GeoNode(
            id = SpatialEngine.HEMI_WEST,
            tier = GeoTier.HEMISPHERE,
            isoCode = "HEMI-W",
            name = BiText("النصف الغربي", "Western Hemisphere"),
            parentId = SpatialEngine.WORLD_ID,
            center = GeoCoordinate(0.0, -90.0),
            bounds = GeoBoundingBox(-90.0, 90.0, -180.0, 0.0)
        ),
        // Quadrants
        GeoNode(
            id = SpatialEngine.QUAD_NE,
            tier = GeoTier.QUADRANT,
            isoCode = "QUAD-NE",
            name = BiText("الربع الشمالي الشرقي", "Northeast Quadrant"),
            parentId = SpatialEngine.HEMI_EAST,
            center = GeoCoordinate(45.0, 90.0),
            bounds = GeoBoundingBox(0.0, 90.0, 0.0, 180.0)
        ),
        GeoNode(
            id = SpatialEngine.QUAD_NW,
            tier = GeoTier.QUADRANT,
            isoCode = "QUAD-NW",
            name = BiText("الربع الشمالي الغربي", "Northwest Quadrant"),
            parentId = SpatialEngine.HEMI_WEST,
            center = GeoCoordinate(45.0, -90.0),
            bounds = GeoBoundingBox(0.0, 90.0, -180.0, 0.0)
        ),
        GeoNode(
            id = SpatialEngine.QUAD_SE,
            tier = GeoTier.QUADRANT,
            isoCode = "QUAD-SE",
            name = BiText("الربع الجنوبي الشرقي", "Southeast Quadrant"),
            parentId = SpatialEngine.HEMI_EAST,
            center = GeoCoordinate(-45.0, 90.0),
            bounds = GeoBoundingBox(-90.0, 0.0, 0.0, 180.0)
        ),
        GeoNode(
            id = SpatialEngine.QUAD_SW,
            tier = GeoTier.QUADRANT,
            isoCode = "QUAD-SW",
            name = BiText("الربع الجنوبي الغربي", "Southwest Quadrant"),
            parentId = SpatialEngine.HEMI_WEST,
            center = GeoCoordinate(-45.0, -90.0),
            bounds = GeoBoundingBox(-90.0, 0.0, -180.0, 0.0)
        ),
        // Continents
        GeoNode("continent:eu", GeoTier.CONTINENT, "EU", BiText("أوروبا", "Europe"), SpatialEngine.WORLD_ID, GeoCoordinate(50.0, 15.0), GeoBoundingBox(34.0, 72.0, -25.0, 65.0)),
        GeoNode("continent:af", GeoTier.CONTINENT, "AF", BiText("أفريقيا", "Africa"), SpatialEngine.WORLD_ID, GeoCoordinate(5.0, 20.0), GeoBoundingBox(-36.0, 38.0, -20.0, 52.0)),
        GeoNode("continent:as", GeoTier.CONTINENT, "AS", BiText("آسيا", "Asia"), SpatialEngine.WORLD_ID, GeoCoordinate(34.0, 100.0), GeoBoundingBox(-12.0, 78.0, 25.0, 180.0)),
        GeoNode("continent:na", GeoTier.CONTINENT, "NA", BiText("أمريكا الشمالية", "North America"), SpatialEngine.WORLD_ID, GeoCoordinate(40.0, -100.0), GeoBoundingBox(7.0, 83.0, -170.0, -52.0)),
        GeoNode("continent:sa", GeoTier.CONTINENT, "SA", BiText("أمريكا الجنوبية", "South America"), SpatialEngine.WORLD_ID, GeoCoordinate(-15.0, -60.0), GeoBoundingBox(-56.0, 13.0, -82.0, -34.0)),
        GeoNode("continent:oc", GeoTier.CONTINENT, "OC", BiText("أوقيانوسيا", "Oceania"), SpatialEngine.WORLD_ID, GeoCoordinate(-25.0, 135.0), GeoBoundingBox(-48.0, 0.0, 110.0, 180.0)),

        // Countries
        GeoNode("country:sd", GeoTier.COUNTRY, "SD", BiText("السودان", "Sudan"), "continent:af", GeoCoordinate(15.5, 32.5), GeoBoundingBox(8.6, 22.3, 21.8, 38.6)),
        GeoNode("country:eg", GeoTier.COUNTRY, "EG", BiText("مصر", "Egypt"), "continent:af", GeoCoordinate(26.8, 30.8), GeoBoundingBox(22.0, 31.7, 24.7, 36.9)),
        GeoNode("country:tn", GeoTier.COUNTRY, "TN", BiText("تونس", "Tunisia"), "continent:af", GeoCoordinate(34.0, 9.5), GeoBoundingBox(30.2, 37.6, 7.5, 11.6)),
        GeoNode("country:fr", GeoTier.COUNTRY, "FR", BiText("فرنسا", "France"), "continent:eu", GeoCoordinate(46.6, 2.2), GeoBoundingBox(41.3, 51.2, -5.2, 9.6)),
        GeoNode("country:de", GeoTier.COUNTRY, "DE", BiText("ألمانيا", "Germany"), "continent:eu", GeoCoordinate(51.1, 10.4), GeoBoundingBox(47.2, 55.1, 5.8, 15.1)),
        GeoNode("country:gb", GeoTier.COUNTRY, "GB", BiText("المملكة المتحدة", "United Kingdom"), "continent:eu", GeoCoordinate(53.5, -1.5), GeoBoundingBox(49.8, 60.9, -8.7, 1.8)),
        GeoNode("country:es", GeoTier.COUNTRY, "ES", BiText("إسبانيا", "Spain"), "continent:eu", GeoCoordinate(40.4, -3.7), GeoBoundingBox(35.9, 43.9, -9.4, 4.4)),
        GeoNode("country:it", GeoTier.COUNTRY, "IT", BiText("إيطاليا", "Italy"), "continent:eu", GeoCoordinate(42.8, 12.6), GeoBoundingBox(36.6, 47.2, 6.6, 18.6)),
        GeoNode("country:se", GeoTier.COUNTRY, "SE", BiText("السويد", "Sweden"), "continent:eu", GeoCoordinate(60.1, 18.6), GeoBoundingBox(55.3, 69.1, 10.9, 24.2)),
        GeoNode("country:ch", GeoTier.COUNTRY, "CH", BiText("سويسرا", "Switzerland"), "continent:eu", GeoCoordinate(46.8, 8.2), GeoBoundingBox(45.8, 47.9, 5.9, 10.6)),
        GeoNode("country:sa", GeoTier.COUNTRY, "SA", BiText("المملكة العربية السعودية", "Saudi Arabia"), "continent:as", GeoCoordinate(24.0, 45.0), GeoBoundingBox(16.3, 32.2, 34.4, 55.7)),
        GeoNode("country:ae", GeoTier.COUNTRY, "AE", BiText("الإمارات", "UAE"), "continent:as", GeoCoordinate(24.5, 54.4), GeoBoundingBox(22.6, 26.2, 51.5, 56.5)),
        GeoNode("country:jp", GeoTier.COUNTRY, "JP", BiText("اليابان", "Japan"), "continent:as", GeoCoordinate(36.2, 138.2), GeoBoundingBox(24.0, 45.6, 122.9, 146.0)),
        GeoNode("country:kr", GeoTier.COUNTRY, "KR", BiText("كوريا الجنوبية", "South Korea"), "continent:as", GeoCoordinate(36.5, 127.8), GeoBoundingBox(33.1, 38.7, 124.5, 131.0)),
        GeoNode("country:tr", GeoTier.COUNTRY, "TR", BiText("تركيا", "Turkey"), "continent:eu", GeoCoordinate(40.5, 29.0), GeoBoundingBox(35.8, 42.2, 25.6, 44.9)),
        GeoNode("country:us", GeoTier.COUNTRY, "US", BiText("الولايات المتحدة", "United States"), "continent:na", GeoCoordinate(39.8, -98.5), GeoBoundingBox(24.3, 49.5, -125.0, -66.8)),
        GeoNode("country:br", GeoTier.COUNTRY, "BR", BiText("البرازيل", "Brazil"), "continent:sa", GeoCoordinate(-14.2, -51.9), GeoBoundingBox(-33.8, 5.3, -74.0, -34.7)),
        GeoNode("country:au", GeoTier.COUNTRY, "AU", BiText("أستراليا", "Australia"), "continent:oc", GeoCoordinate(-25.3, 133.8), GeoBoundingBox(-43.7, -10.5, 113.0, 154.0)),

        // States / Governorates / Provinces
        GeoNode("state:sd:kh", GeoTier.STATE, "SD-KH", BiText("ولاية الخرطوم", "Khartoum State"), "country:sd", GeoCoordinate(15.60, 32.53), GeoBoundingBox(15.10, 16.30, 31.60, 34.40)),
        GeoNode("state:sd:gz", GeoTier.STATE, "SD-GZ", BiText("ولاية الجزيرة", "Al Jazirah State"), "country:sd", GeoCoordinate(14.40, 33.51), GeoBoundingBox(13.60, 15.10, 32.60, 34.20)),
        GeoNode("state:eg:c", GeoTier.STATE, "EG-C", BiText("محافظة القاهرة", "Cairo Governorate"), "country:eg", GeoCoordinate(30.04, 31.23), GeoBoundingBox(29.70, 30.35, 31.05, 31.85)),
        GeoNode("state:tn:tunis", GeoTier.STATE, "TN-11", BiText("ولاية تونس", "Tunis Governorate"), "country:tn", GeoCoordinate(36.8, 10.18), GeoBoundingBox(36.6, 37.0, 9.9, 10.4)),
        GeoNode("state:tn:sfax", GeoTier.STATE, "TN-61", BiText("ولاية صفاقس", "Sfax Governorate"), "country:tn", GeoCoordinate(34.74, 10.76), GeoBoundingBox(34.3, 35.2, 10.2, 11.2)),
        GeoNode("state:tn:sousse", GeoTier.STATE, "TN-51", BiText("ولاية سوسة", "Sousse Governorate"), "country:tn", GeoCoordinate(35.83, 10.64), GeoBoundingBox(35.5, 36.2, 10.2, 10.9)),
        GeoNode("state:fr:idf", GeoTier.STATE, "FR-IDF", BiText("إيل دو فرانس", "Île-de-France"), "country:fr", GeoCoordinate(48.85, 2.35), GeoBoundingBox(48.1, 49.3, 1.4, 3.6)),
        GeoNode("state:de:be", GeoTier.STATE, "DE-BE", BiText("ولاية برلين", "Berlin State"), "country:de", GeoCoordinate(52.52, 13.40), GeoBoundingBox(52.3, 52.7, 13.0, 13.8)),
        GeoNode("state:de:bw", GeoTier.STATE, "DE-BW", BiText("بادن-فورتمبيرغ", "Baden-Württemberg"), "country:de", GeoCoordinate(48.78, 9.18), GeoBoundingBox(47.5, 49.8, 7.5, 10.5)),
        GeoNode("state:de:by", GeoTier.STATE, "DE-BY", BiText("بافاريا", "Bavaria"), "country:de", GeoCoordinate(48.14, 11.58), GeoBoundingBox(47.2, 50.6, 8.9, 13.9)),
        GeoNode("state:gb:eng", GeoTier.STATE, "GB-ENG", BiText("إنجلترا", "England"), "country:gb", GeoCoordinate(52.3, -1.2), GeoBoundingBox(49.9, 55.8, -5.8, 1.8)),
        GeoNode("state:es:md", GeoTier.STATE, "ES-MD", BiText("إقليم مدريد", "Community of Madrid"), "country:es", GeoCoordinate(40.42, -3.70), GeoBoundingBox(39.8, 41.2, -4.6, -3.0)),
        GeoNode("state:it:lom", GeoTier.STATE, "IT-25", BiText("لومبارديا", "Lombardy"), "country:it", GeoCoordinate(45.46, 9.19), GeoBoundingBox(44.6, 46.7, 8.4, 11.5)),
        GeoNode("state:se:ab", GeoTier.STATE, "SE-AB", BiText("مقاطعة ستوكهولم", "Stockholm County"), "country:se", GeoCoordinate(59.33, 18.07), GeoBoundingBox(58.7, 60.3, 17.2, 19.5)),
        GeoNode("state:ch:zh", GeoTier.STATE, "CH-ZH", BiText("كانتون زيورخ", "Canton of Zurich"), "country:ch", GeoCoordinate(47.37, 8.54), GeoBoundingBox(47.1, 47.7, 8.3, 8.99)),
        GeoNode("state:sa:ry", GeoTier.STATE, "SA-01", BiText("منطقة الرياض", "Riyadh Province"), "country:sa", GeoCoordinate(24.71, 46.67), GeoBoundingBox(19.5, 27.5, 42.0, 49.0)),
        GeoNode("state:ae:du", GeoTier.STATE, "AE-DU", BiText("إمارة دبي", "Emirate of Dubai"), "country:ae", GeoCoordinate(25.20, 55.27), GeoBoundingBox(24.7, 25.4, 54.8, 55.6)),
        GeoNode("state:jp:13", GeoTier.STATE, "JP-13", BiText("محافظة طوكيو", "Tokyo Metropolis"), "country:jp", GeoCoordinate(35.68, 139.69), GeoBoundingBox(35.4, 36.0, 138.9, 140.0)),
        GeoNode("state:kr:11", GeoTier.STATE, "KR-11", BiText("مقاطعة سيول", "Seoul Capital Area"), "country:kr", GeoCoordinate(37.56, 126.97), GeoBoundingBox(37.3, 37.8, 126.7, 127.3)),
        GeoNode("state:tr:34", GeoTier.STATE, "TR-34", BiText("ولاية إسطنبول", "Istanbul Province"), "country:tr", GeoCoordinate(41.01, 28.97), GeoBoundingBox(40.7, 41.6, 27.9, 29.9)),
        GeoNode("state:us:ca", GeoTier.STATE, "US-CA", BiText("كاليفورنيا", "California"), "country:us", GeoCoordinate(37.77, -122.41), GeoBoundingBox(32.5, 42.1, -124.5, -114.1)),
        GeoNode("state:br:sp", GeoTier.STATE, "BR-SP", BiText("ساو باولو", "São Paulo State"), "country:br", GeoCoordinate(-23.55, -46.63), GeoBoundingBox(-25.3, -19.7, -53.1, -44.1)),
        GeoNode("state:au:nsw", GeoTier.STATE, "AU-NSW", BiText("نيوساوث ويلز", "New South Wales"), "country:au", GeoCoordinate(-33.86, 151.20), GeoBoundingBox(-37.6, -28.1, 140.9, 153.7)),

        // Cities
        GeoNode("city:sd:khartoum", GeoTier.CITY, "KRT", BiText("مدينة الخرطوم", "Khartoum"), "state:sd:kh", GeoCoordinate(15.5007, 32.5599), GeoBoundingBox(15.38, 15.65, 32.42, 32.72)),
        GeoNode("city:sd:omdurman", GeoTier.CITY, "OMD", BiText("أم درمان", "Omdurman"), "state:sd:kh", GeoCoordinate(15.6445, 32.4777), GeoBoundingBox(15.55, 15.78, 32.35, 32.55)),
        GeoNode("city:sd:wadmadani", GeoTier.CITY, "WMD", BiText("ود مدني", "Wad Madani"), "state:sd:gz", GeoCoordinate(14.4012, 33.5199), GeoBoundingBox(14.32, 14.48, 33.42, 33.62)),
        GeoNode("city:eg:cairo", GeoTier.CITY, "CAI", BiText("القاهرة", "Cairo"), "state:eg:c", GeoCoordinate(30.0444, 31.2357), GeoBoundingBox(29.90, 30.20, 31.12, 31.42)),
        GeoNode("city:tn:tunis", GeoTier.CITY, "TUN", BiText("تونس العاصمة", "Tunis"), "state:tn:tunis", GeoCoordinate(36.8065, 10.1815), GeoBoundingBox(36.70, 36.92, 10.05, 10.32)),
        GeoNode("city:tn:sfax", GeoTier.CITY, "SFA", BiText("صفاقس", "Sfax"), "state:tn:sfax", GeoCoordinate(34.7406, 10.7603), GeoBoundingBox(34.65, 34.85, 10.65, 10.88)),
        GeoNode("city:tn:sousse", GeoTier.CITY, "SOU", BiText("سوسة", "Sousse"), "state:tn:sousse", GeoCoordinate(35.8256, 10.6369), GeoBoundingBox(35.75, 35.92, 10.52, 10.72)),
        GeoNode("city:fr:paris", GeoTier.CITY, "PAR", BiText("باريس", "Paris"), "state:fr:idf", GeoCoordinate(48.8566, 2.3522), GeoBoundingBox(48.75, 48.95, 2.20, 2.50)),
        GeoNode("city:de:berlin", GeoTier.CITY, "BER", BiText("برلين", "Berlin"), "state:de:be", GeoCoordinate(52.5200, 13.4050), GeoBoundingBox(52.35, 52.68, 13.08, 13.76)),
        GeoNode("city:de:stuttgart", GeoTier.CITY, "STR", BiText("شتوتغارت", "Stuttgart"), "state:de:bw", GeoCoordinate(48.7758, 9.1829), GeoBoundingBox(48.68, 48.87, 9.03, 9.32)),
        GeoNode("city:de:munich", GeoTier.CITY, "MUC", BiText("ميونخ", "Munich"), "state:de:by", GeoCoordinate(48.1351, 11.5820), GeoBoundingBox(48.05, 48.25, 11.35, 11.75)),
        GeoNode("city:gb:london", GeoTier.CITY, "LON", BiText("لندن", "London"), "state:gb:eng", GeoCoordinate(51.5072, -0.1276), GeoBoundingBox(51.28, 51.70, -0.52, 0.35)),
        GeoNode("city:gb:cambridge", GeoTier.CITY, "CBG", BiText("كامبريدج", "Cambridge"), "state:gb:eng", GeoCoordinate(52.2053, 0.1218), GeoBoundingBox(52.14, 52.26, 0.04, 0.22)),
        GeoNode("city:es:madrid", GeoTier.CITY, "MAD", BiText("مدريد", "Madrid"), "state:es:md", GeoCoordinate(40.4168, -3.7038), GeoBoundingBox(40.30, 40.58, -3.86, -3.52)),
        GeoNode("city:it:milan", GeoTier.CITY, "MIL", BiText("ميلانو", "Milan"), "state:it:lom", GeoCoordinate(45.4642, 9.1900), GeoBoundingBox(45.38, 45.55, 9.04, 9.30)),
        GeoNode("city:se:stockholm", GeoTier.CITY, "STO", BiText("ستوكهولم", "Stockholm"), "state:se:ab", GeoCoordinate(59.3293, 18.0686), GeoBoundingBox(59.22, 59.44, 17.85, 18.25)),
        GeoNode("city:ch:zurich", GeoTier.CITY, "ZRH", BiText("زيورخ", "Zurich"), "state:ch:zh", GeoCoordinate(47.3769, 8.5417), GeoBoundingBox(47.30, 47.46, 8.44, 8.64)),
        GeoNode("city:sa:riyadh", GeoTier.CITY, "RUH", BiText("الرياض", "Riyadh"), "state:sa:ry", GeoCoordinate(24.7136, 46.6753), GeoBoundingBox(24.45, 25.05, 46.40, 46.98)),
        GeoNode("city:ae:dubai", GeoTier.CITY, "DXB", BiText("دبي", "Dubai"), "state:ae:du", GeoCoordinate(25.2048, 55.2708), GeoBoundingBox(24.95, 25.36, 55.05, 55.50)),
        GeoNode("city:jp:tokyo", GeoTier.CITY, "TYO", BiText("طوكيو", "Tokyo"), "state:jp:13", GeoCoordinate(35.6762, 139.6503), GeoBoundingBox(35.52, 35.85, 139.45, 139.95)),
        GeoNode("city:kr:seoul", GeoTier.CITY, "SEL", BiText("سيول", "Seoul"), "state:kr:11", GeoCoordinate(37.5665, 126.9780), GeoBoundingBox(37.42, 37.70, 126.76, 127.18)),
        GeoNode("city:tr:istanbul", GeoTier.CITY, "IST", BiText("إسطنبول", "Istanbul"), "state:tr:34", GeoCoordinate(41.0082, 28.9784), GeoBoundingBox(40.80, 41.32, 28.60, 29.40)),
        GeoNode("city:us:sf", GeoTier.CITY, "SFO", BiText("سان فرانسيسكو", "San Francisco"), "state:us:ca", GeoCoordinate(37.7749, -122.4194), GeoBoundingBox(37.68, 37.84, -122.52, -122.34)),
        GeoNode("city:br:saopaulo", GeoTier.CITY, "SAO", BiText("ساو باولو", "São Paulo"), "state:br:sp", GeoCoordinate(-23.5505, -46.6333), GeoBoundingBox(-23.85, -23.35, -46.85, -46.35)),
        GeoNode("city:au:sydney", GeoTier.CITY, "SYD", BiText("سيدني", "Sydney"), "state:au:nsw", GeoCoordinate(-33.8688, 151.2093), GeoBoundingBox(-34.10, -33.65, 150.90, 151.40))
    )
}
