package com.example.engine

import com.example.model.AppLanguage
import com.example.model.CloseFriendEntry
import com.example.model.FamilyPersonNode
import com.example.model.FamilyUnion
import com.example.model.ProfileFamilyGraph
import java.util.UUID

/**
 * Computed family tree output matching `FamilyEngine.build(...)` in `profile-template.html`.
 */
data class ComputedGrandparents(
    val pf: FamilyPersonNode? = null,
    val pm: FamilyPersonNode? = null,
    val mf: FamilyPersonNode? = null,
    val mm: FamilyPersonNode? = null
)

data class ComputedSpouseGroup(
    val person: FamilyPersonNode,
    val union: FamilyUnion,
    val relationKey: String,
    val children: List<FamilyPersonNode>
)

data class ComputedOtherParentChildren(
    val parentId: String?,
    val parent: FamilyPersonNode?,
    val children: List<FamilyPersonNode>
)

data class ComputedSiblings(
    val full: List<FamilyPersonNode> = emptyList(),
    val paternal: List<FamilyPersonNode> = emptyList(),
    val maternal: List<FamilyPersonNode> = emptyList()
) {
    val total: Int get() = full.size + paternal.size + maternal.size
}

data class ComputedUncleAuntBranch(
    val key: String,
    val fatherId: String?,
    val motherId: String?,
    val father: FamilyPersonNode?,
    val mother: FamilyPersonNode?,
    val isFull: Boolean,
    val male: List<FamilyPersonNode>,
    val female: List<FamilyPersonNode>
) {
    val allMembers: List<FamilyPersonNode> get() = male + female
}

data class ComputedGrandchildItem(
    val person: FamilyPersonNode,
    val otherParent: FamilyPersonNode?
)

data class ComputedGrandchildrenGroup(
    val viaChild: FamilyPersonNode,
    val items: List<ComputedGrandchildItem>
)

data class ComputedFamilyAchiever(
    val person: FamilyPersonNode,
    val relationKey: String
)

data class ComputedFamilyStats(
    val siblings: Int,
    val spouses: Int,
    val children: Int,
    val grandchildren: Int,
    val paternal: Int,
    val maternal: Int
)

data class BuiltFamilyTree(
    val root: FamilyPersonNode,
    val father: FamilyPersonNode?,
    val mother: FamilyPersonNode?,
    val gp: ComputedGrandparents,
    val spouses: List<ComputedSpouseGroup>,
    val otherParents: List<ComputedOtherParentChildren>,
    val siblings: ComputedSiblings,
    val paternal: List<ComputedUncleAuntBranch>,
    val maternal: List<ComputedUncleAuntBranch>,
    val grandchildren: List<ComputedGrandchildrenGroup>,
    val achievers: List<ComputedFamilyAchiever>,
    val placed: Map<String, String>,
    val peopleById: Map<String, FamilyPersonNode>,
    val conflicts: List<String>,
    val stats: ComputedFamilyStats
)

/**
 * Exact Kotlin implementation of `FamilyEngine` from `profile-template.html`.
 * Derives every relation cleanly from `fatherId`, `motherId`, and confirmed public `unions`,
 * rejecting self-parenting, wrong-gender parents, duplicate placements, and ancestry cycles.
 */
object FamilyTreeEngine {

    private val tierWeight = mapOf("legend" to 0, "gold" to 1, "emerald" to 2, "silver" to 3)
    private val relationOrder = listOf(
        "father", "mother", "pf", "pm", "mf", "mm",
        "wife", "husband", "fiancee", "fiance", "partner_f", "partner_m",
        "son", "daughter",
        "bro_full", "sis_full", "bro_paternal", "sis_paternal", "bro_maternal", "sis_maternal",
        "uncle_p", "aunt_p", "uncle_m", "aunt_m",
        "gson", "gdaughter"
    )

    private val byBornComparator = Comparator<FamilyPersonNode> { a, b ->
        val ba = a.born.ifBlank { "9999" }
        val bb = b.born.ifBlank { "9999" }
        val c = ba.compareTo(bb)
        if (c != 0) c else a.name.compareTo(b.name)
    }

    fun build(
        graph: ProfileFamilyGraph,
        rootFallbackName: String,
        rootFallbackPhotoBase64: String,
        rootFallbackInitials: String,
        rootPrimaryTitleAr: String = "",
        rootPrimaryTitleEn: String = "",
        rootPrimaryTitleKind: String = "achievement",
        rootPrimaryTitleTier: String = "gold",
        rootPrimaryTitleIcon: String = "crown"
    ): BuiltFamilyTree {
        val rootId = graph.userId.ifBlank { "root" }
        val conflicts = mutableListOf<String>()
        val people = LinkedHashMap<String, FamilyPersonNode>()

        graph.people.forEach { p ->
            if (p.id.isBlank()) return@forEach
            if (people.containsKey(p.id)) {
                conflicts.add("duplicate-id:${p.id}")
            } else {
                people[p.id] = p.copy(
                    fatherId = p.fatherId?.takeIf { it.isNotBlank() },
                    motherId = p.motherId?.takeIf { it.isNotBlank() }
                )
            }
        }

        // Ensure root person exists and reflects live owner displayName/photo/title
        val existingRoot = people[rootId]
        val resolvedRoot = (existingRoot ?: FamilyPersonNode(id = rootId, name = rootFallbackName))
            .copy(
                id = rootId,
                name = rootFallbackName.ifBlank { existingRoot?.name.orEmpty() },
                photoBase64 = rootFallbackPhotoBase64.ifBlank { existingRoot?.photoBase64.orEmpty() },
                initials = rootFallbackInitials.ifBlank { existingRoot?.initials.orEmpty() },
                titleLabelAr = rootPrimaryTitleAr.ifBlank { existingRoot?.titleLabelAr.orEmpty() },
                titleLabelEn = rootPrimaryTitleEn.ifBlank { existingRoot?.titleLabelEn.orEmpty() },
                titleKind = if (rootPrimaryTitleAr.isNotBlank() || rootPrimaryTitleEn.isNotBlank()) rootPrimaryTitleKind else (existingRoot?.titleKind ?: "achievement"),
                titleTier = if (rootPrimaryTitleAr.isNotBlank() || rootPrimaryTitleEn.isNotBlank()) rootPrimaryTitleTier else (existingRoot?.titleTier ?: "gold"),
                titleIcon = if (rootPrimaryTitleAr.isNotBlank() || rootPrimaryTitleEn.isNotBlank()) rootPrimaryTitleIcon else (existingRoot?.titleIcon ?: "crown")
            )
        people[rootId] = resolvedRoot

        // 1) Reject impossible parent links (missing, self-parent, wrong gender)
        for (id in people.keys.toList()) {
            var node = people[id] ?: continue
            var fid = node.fatherId
            var mid = node.motherId
            if (fid != null) {
                val q = people[fid]
                if (q == null) {
                    fid = null
                } else if (q.id == node.id) {
                    conflicts.add("self-parent:${node.id}")
                    fid = null
                } else if (q.gender == "f") {
                    conflicts.add("parent-gender:${node.id}:$fid")
                    fid = null
                }
            }
            if (mid != null) {
                val q = people[mid]
                if (q == null) {
                    mid = null
                } else if (q.id == node.id) {
                    conflicts.add("self-parent:${node.id}")
                    mid = null
                } else if (q.gender == "m") {
                    conflicts.add("parent-gender:${node.id}:$mid")
                    mid = null
                }
            }
            if (fid != node.fatherId || mid != node.motherId) {
                node = node.copy(fatherId = fid, motherId = mid)
                people[id] = node
            }
        }

        // 2) Reject ancestry cycles
        fun reaches(from: String?, target: String): Boolean {
            val seen = HashSet<String>()
            val stack = ArrayDeque<String>()
            if (from != null) stack.addLast(from)
            while (stack.isNotEmpty()) {
                val cur = stack.removeLast()
                if (!seen.add(cur)) continue
                if (cur == target) return true
                val q = people[cur] ?: continue
                q.fatherId?.let { stack.addLast(it) }
                q.motherId?.let { stack.addLast(it) }
            }
            return false
        }
        for (id in people.keys.toList()) {
            var node = people[id] ?: continue
            var fid = node.fatherId
            var mid = node.motherId
            if (fid != null && reaches(fid, node.id)) {
                conflicts.add("cycle:${node.id}:$fid")
                fid = null
            }
            if (mid != null && reaches(mid, node.id)) {
                conflicts.add("cycle:${node.id}:$mid")
                mid = null
            }
            if (fid != node.fatherId || mid != node.motherId) {
                node = node.copy(fatherId = fid, motherId = mid)
                people[id] = node
            }
        }

        // 3) Children index
        val kidsMap = HashMap<String, MutableList<FamilyPersonNode>>()
        people.values.forEach { p ->
            p.fatherId?.let { fid -> kidsMap.getOrPut(fid) { mutableListOf() }.add(p) }
            p.motherId?.let { mid -> kidsMap.getOrPut(mid) { mutableListOf() }.add(p) }
        }
        fun childrenOf(parentId: String?): List<FamilyPersonNode> =
            if (parentId.isNullOrBlank()) emptyList()
            else kidsMap[parentId].orEmpty().sortedWith(byBornComparator)

        // 4) Confirmed + public unions deduplicated
        val unionSeen = HashSet<String>()
        val validUnions = graph.unions.filter { u ->
            if (u.status != "confirmed" || !u.isPublic) return@filter false
            if (u.a.isBlank() || u.b.isBlank() || u.a == u.b) return@filter false
            if (!people.containsKey(u.a) || !people.containsKey(u.b)) return@filter false
            val pairKey = listOf(u.a, u.b).sorted().joinToString("|") + "|" + u.type.ifBlank { "marriage" }
            unionSeen.add(pairKey)
        }

        val root = people[rootId]!!
        val placed = LinkedHashMap<String, String>()
        placed[root.id] = "self"
        fun take(p: FamilyPersonNode?, rel: String): FamilyPersonNode? {
            if (p == null) return null
            if (placed.containsKey(p.id)) return null
            placed[p.id] = rel
            return p
        }
        fun g(p: FamilyPersonNode?, male: String, female: String): String =
            if (p?.gender == "f") female else male

        // Parents & Grandparents
        val father = take(root.fatherId?.let { people[it] }, "father")
        val mother = take(root.motherId?.let { people[it] }, "mother")
        val gp = ComputedGrandparents(
            pf = father?.fatherId?.let { take(people[it], "pf") },
            pm = father?.motherId?.let { take(people[it], "pm") },
            mf = mother?.fatherId?.let { take(people[it], "mf") },
            mm = mother?.motherId?.let { take(people[it], "mm") }
        )

        // Spouses & Children
        val myUnions = validUnions
            .filter { it.a == root.id || it.b == root.id }
            .sortedBy { it.order }
        val marriages = myUnions.filter { it.type.ifBlank { "marriage" } == "marriage" }
        val shownUnions = if (marriages.isNotEmpty()) marriages else myUnions.filter { it.type == "engagement" || it.type == "partner" }

        data class MutableSpouse(
            val person: FamilyPersonNode,
            val union: FamilyUnion,
            val rel: String,
            val children: MutableList<FamilyPersonNode> = mutableListOf()
        )
        val mutableSpouses = mutableListOf<MutableSpouse>()
        shownUnions.forEach { u ->
            val other = people[if (u.a == root.id) u.b else u.a]
            val rel = when (u.type.ifBlank { "marriage" }) {
                "marriage" -> g(other, "husband", "wife")
                "engagement" -> g(other, "fiance", "fiancee")
                else -> g(other, "partner_m", "partner_f")
            }
            val p = take(other, rel)
            if (p != null) mutableSpouses.add(MutableSpouse(p, u, rel))
        }

        val myKids = childrenOf(root.id)
        val otherParentsMap = LinkedHashMap<String?, MutableList<FamilyPersonNode>>()
        myKids.forEach { child ->
            val otherId = if (child.fatherId == root.id) child.motherId else child.fatherId
            val p = take(child, g(child, "son", "daughter")) ?: return@forEach
            val sp = mutableSpouses.firstOrNull { it.person.id == otherId }
            if (sp != null) {
                sp.children.add(p)
            } else {
                otherParentsMap.getOrPut(otherId) { mutableListOf() }.add(p)
            }
        }
        val spouses = mutableSpouses.map { ComputedSpouseGroup(it.person, it.union, it.rel, it.children.toList()) }
        val otherParents = otherParentsMap.map { (parentId, list) ->
            ComputedOtherParentChildren(parentId, parentId?.let { people[it] }, list.toList())
        }

        // Siblings (full / paternal / maternal)
        val fullSibs = mutableListOf<FamilyPersonNode>()
        val patSibs = mutableListOf<FamilyPersonNode>()
        val matSibs = mutableListOf<FamilyPersonNode>()
        val fId = root.fatherId
        val mId = root.motherId
        val sibCandidates = LinkedHashMap<String, FamilyPersonNode>()
        (childrenOf(fId) + childrenOf(mId)).forEach { s ->
            if (s.id != root.id) sibCandidates[s.id] = s
        }
        sibCandidates.values.sortedWith(byBornComparator).forEach { s ->
            val sameF = fId != null && s.fatherId == fId
            val sameM = mId != null && s.motherId == mId
            val kind = when {
                sameF && sameM -> "full"
                sameF -> "paternal"
                else -> "maternal"
            }
            val p = take(s, g(s, "bro_", "sis_") + kind) ?: return@forEach
            when (kind) {
                "full" -> fullSibs.add(p)
                "paternal" -> patSibs.add(p)
                else -> matSibs.add(p)
            }
        }
        val siblings = ComputedSiblings(fullSibs, patSibs, matSibs)

        // Uncles & Aunts grouped by grandparents' unions
        fun computeUncleBranches(parent: FamilyPersonNode?, side: String): List<ComputedUncleAuntBranch> {
            if (parent == null) return emptyList()
            val gf = parent.fatherId
            val gm = parent.motherId
            val cand = LinkedHashMap<String, FamilyPersonNode>()
            (childrenOf(gf) + childrenOf(gm)).forEach { s ->
                if (s.id != parent.id) cand[s.id] = s
            }
            data class MutableBranch(
                val key: String,
                val fatherId: String?,
                val motherId: String?,
                val isFull: Boolean,
                val male: MutableList<FamilyPersonNode> = mutableListOf(),
                val female: MutableList<FamilyPersonNode> = mutableListOf()
            )
            val grouped = LinkedHashMap<String, MutableBranch>()
            cand.values.sortedWith(byBornComparator).forEach { s ->
                val key = "${s.fatherId ?: "?"}|${s.motherId ?: "?"}"
                val b = grouped.getOrPut(key) {
                    MutableBranch(key, s.fatherId, s.motherId, s.fatherId == gf && s.motherId == gm)
                }
                val rel = if (side == "p") g(s, "uncle_p", "aunt_p") else g(s, "uncle_m", "aunt_m")
                val p = take(s, rel) ?: return@forEach
                if (p.gender == "f") b.female.add(p) else b.male.add(p)
            }
            return grouped.values
                .filter { it.male.isNotEmpty() || it.female.isNotEmpty() }
                .sortedByDescending { it.isFull }
                .map { b ->
                    ComputedUncleAuntBranch(
                        key = b.key,
                        fatherId = b.fatherId,
                        motherId = b.motherId,
                        father = b.fatherId?.let { people[it] },
                        mother = b.motherId?.let { people[it] },
                        isFull = b.isFull,
                        male = b.male.toList(),
                        female = b.female.toList()
                    )
                }
        }
        val paternal = computeUncleBranches(father ?: root.fatherId?.let { people[it] }, "p")
        val maternal = computeUncleBranches(mother ?: root.motherId?.let { people[it] }, "m")

        // Grandchildren
        val grandchildren = mutableListOf<ComputedGrandchildrenGroup>()
        myKids.forEach { child ->
            val items = mutableListOf<ComputedGrandchildItem>()
            childrenOf(child.id).forEach { gc ->
                val p = take(gc, g(gc, "gson", "gdaughter")) ?: return@forEach
                val otherParentId = if (gc.fatherId == child.id) gc.motherId else gc.fatherId
                items.add(ComputedGrandchildItem(p, otherParentId?.let { people[it] }))
            }
            if (items.isNotEmpty()) {
                grandchildren.add(ComputedGrandchildrenGroup(child, items))
            }
        }

        // Achievers (placed relatives holding real verified titles, excluding self and private members)
        val achievers = placed.entries
            .mapNotNull { (id, rel) ->
                if (rel == "self") return@mapNotNull null
                val p = people[id] ?: return@mapNotNull null
                if (p.isPrivate || !p.hasTitle) return@mapNotNull null
                ComputedFamilyAchiever(p, rel)
            }
            .sortedWith(
                compareBy<ComputedFamilyAchiever>(
                    { tierWeight[it.person.titleTier] ?: 4 },
                    { relationOrder.indexOf(it.relationKey).let { idx -> if (idx < 0) 99 else idx } }
                )
            )

        val childrenCount = spouses.sumOf { it.children.size } + otherParents.sumOf { it.children.size }
        val grandCount = grandchildren.sumOf { it.items.size }
        val patCount = paternal.sumOf { it.allMembers.size }
        val matCount = maternal.sumOf { it.allMembers.size }

        return BuiltFamilyTree(
            root = root,
            father = father,
            mother = mother,
            gp = gp,
            spouses = spouses,
            otherParents = otherParents,
            siblings = siblings,
            paternal = paternal,
            maternal = maternal,
            grandchildren = grandchildren,
            achievers = achievers,
            placed = placed,
            peopleById = people,
            conflicts = conflicts,
            stats = ComputedFamilyStats(
                siblings = siblings.total,
                spouses = spouses.size,
                children = childrenCount,
                grandchildren = grandCount,
                paternal = patCount,
                maternal = matCount
            )
        )
    }

    /**
     * Adds a real relative to the owner's [ProfileFamilyGraph] based on [relationKey].
     */
    fun addRelative(
        graph: ProfileFamilyGraph,
        ownerId: String,
        ownerName: String,
        relationKey: String,
        relativeName: String,
        relativeGender: String,
        relativePhotoBase64: String = "",
        linkedUserId: String = "",
        isPrivate: Boolean = false,
        titleLabelAr: String = "",
        titleLabelEn: String = "",
        titleTier: String = "gold",
        titleKind: String = "achievement",
        titleIcon: String = "trophy"
    ): ProfileFamilyGraph {
        val cleanName = relativeName.trim()
        if (cleanName.isBlank()) return graph

        val rootId = ownerId.ifBlank { graph.userId.ifBlank { "root" } }
        val people = graph.people.toMutableList()
        val unions = graph.unions.toMutableList()

        fun ensureRoot(): FamilyPersonNode {
            val idx = people.indexOfFirst { it.id == rootId }
            return if (idx >= 0) people[idx] else {
                val created = FamilyPersonNode(id = rootId, name = ownerName)
                people.add(0, created)
                created
            }
        }

        fun upsertPerson(node: FamilyPersonNode) {
            val idx = people.indexOfFirst { it.id == node.id }
            if (idx >= 0) people[idx] = node else people.add(node)
        }

        val root = ensureRoot()
        val newId = linkedUserId.ifBlank { "fam_${UUID.randomUUID().toString().take(8)}" }
        val normalizedGender = when (relationKey) {
            "father", "pf", "mf", "husband", "fiance", "son", "bro_full", "bro_paternal", "bro_maternal", "uncle_p", "uncle_m", "gson" -> "m"
            "mother", "pm", "mm", "wife", "fiancee", "daughter", "sis_full", "sis_paternal", "sis_maternal", "aunt_p", "aunt_m", "gdaughter" -> "f"
            else -> if (relativeGender == "f") "f" else "m"
        }

        var newPerson = FamilyPersonNode(
            id = newId,
            name = cleanName,
            photoBase64 = relativePhotoBase64,
            gender = normalizedGender,
            isPrivate = isPrivate,
            linkedUserId = linkedUserId,
            titleLabelAr = titleLabelAr,
            titleLabelEn = titleLabelEn,
            titleTier = titleTier,
            titleKind = titleKind,
            titleIcon = titleIcon
        )

        when (relationKey) {
            "father" -> {
                upsertPerson(newPerson)
                upsertPerson(root.copy(fatherId = newId))
                if (!root.motherId.isNullOrBlank()) {
                    unions.add(FamilyUnion("u_${newId}_${root.motherId}", newId, root.motherId, "marriage", "confirmed", true))
                }
            }
            "mother" -> {
                upsertPerson(newPerson)
                upsertPerson(root.copy(motherId = newId))
                if (!root.fatherId.isNullOrBlank()) {
                    unions.add(FamilyUnion("u_${root.fatherId}_${newId}", root.fatherId, newId, "marriage", "confirmed", true))
                }
            }
            "pf" -> {
                val father = root.fatherId?.let { id -> people.firstOrNull { it.id == id } }
                if (father != null) {
                    upsertPerson(newPerson)
                    upsertPerson(father.copy(fatherId = newId))
                }
            }
            "pm" -> {
                val father = root.fatherId?.let { id -> people.firstOrNull { it.id == id } }
                if (father != null) {
                    upsertPerson(newPerson)
                    upsertPerson(father.copy(motherId = newId))
                }
            }
            "mf" -> {
                val mother = root.motherId?.let { id -> people.firstOrNull { it.id == id } }
                if (mother != null) {
                    upsertPerson(newPerson)
                    upsertPerson(mother.copy(fatherId = newId))
                }
            }
            "mm" -> {
                val mother = root.motherId?.let { id -> people.firstOrNull { it.id == id } }
                if (mother != null) {
                    upsertPerson(newPerson)
                    upsertPerson(mother.copy(motherId = newId))
                }
            }
            "wife", "husband", "fiance", "fiancee", "partner_m", "partner_f" -> {
                upsertPerson(newPerson)
                val uType = when (relationKey) {
                    "wife", "husband" -> "marriage"
                    "fiance", "fiancee" -> "engagement"
                    else -> "partner"
                }
                unions.add(
                    FamilyUnion(
                        id = "u_${rootId}_${newId}",
                        a = rootId,
                        b = newId,
                        type = uType,
                        status = "confirmed",
                        isPublic = true,
                        order = unions.size + 1
                    )
                )
            }
            "son", "daughter" -> {
                val isRootFemale = root.gender == "f"
                val firstSpouseId = unions.firstOrNull {
                    it.status == "confirmed" && it.isPublic && (it.a == rootId || it.b == rootId)
                }?.let { if (it.a == rootId) it.b else it.a }
                newPerson = if (isRootFemale) {
                    newPerson.copy(motherId = rootId, fatherId = firstSpouseId)
                } else {
                    newPerson.copy(fatherId = rootId, motherId = firstSpouseId)
                }
                upsertPerson(newPerson)
            }
            "bro_full", "sis_full" -> {
                newPerson = newPerson.copy(fatherId = root.fatherId, motherId = root.motherId)
                upsertPerson(newPerson)
            }
            "bro_paternal", "sis_paternal" -> {
                newPerson = newPerson.copy(fatherId = root.fatherId, motherId = null)
                upsertPerson(newPerson)
            }
            "bro_maternal", "sis_maternal" -> {
                newPerson = newPerson.copy(fatherId = null, motherId = root.motherId)
                upsertPerson(newPerson)
            }
            "uncle_p", "aunt_p" -> {
                val father = root.fatherId?.let { id -> people.firstOrNull { it.id == id } }
                if (father != null) {
                    newPerson = newPerson.copy(fatherId = father.fatherId, motherId = father.motherId)
                    upsertPerson(newPerson)
                }
            }
            "uncle_m", "aunt_m" -> {
                val mother = root.motherId?.let { id -> people.firstOrNull { it.id == id } }
                if (mother != null) {
                    newPerson = newPerson.copy(fatherId = mother.fatherId, motherId = mother.motherId)
                    upsertPerson(newPerson)
                }
            }
            else -> upsertPerson(newPerson)
        }

        return graph.copy(
            userId = rootId,
            people = people,
            unions = unions
        )
    }

    fun relationLabel(key: String, language: AppLanguage): String {
        val isAr = language == AppLanguage.AR
        return when (key) {
            "self" -> if (isAr) "صاحب الملف" else "Profile owner"
            "father" -> if (isAr) "الأب" else "Father"
            "mother" -> if (isAr) "الأم" else "Mother"
            "pf" -> if (isAr) "الجد لأب" else "Paternal grandfather"
            "pm" -> if (isAr) "الجدة لأب" else "Paternal grandmother"
            "mf" -> if (isAr) "الجد لأم" else "Maternal grandfather"
            "mm" -> if (isAr) "الجدة لأم" else "Maternal grandmother"
            "wife" -> if (isAr) "الزوجة" else "Wife"
            "husband" -> if (isAr) "الزوج" else "Husband"
            "fiancee" -> if (isAr) "الخطيبة" else "Fiancée"
            "fiance" -> if (isAr) "الخطيب" else "Fiancé"
            "partner_f", "partner_m" -> if (isAr) (if (key == "partner_f") "الشريكة" else "الشريك") else "Partner"
            "son" -> if (isAr) "ابن" else "Son"
            "daughter" -> if (isAr) "ابنة" else "Daughter"
            "bro_full" -> if (isAr) "أخ شقيق" else "Brother"
            "sis_full" -> if (isAr) "أخت شقيقة" else "Sister"
            "bro_paternal" -> if (isAr) "أخ لأب" else "Paternal half-brother"
            "sis_paternal" -> if (isAr) "أخت لأب" else "Paternal half-sister"
            "bro_maternal" -> if (isAr) "أخ لأم" else "Maternal half-brother"
            "sis_maternal" -> if (isAr) "أخت لأم" else "Maternal half-sister"
            "uncle_p" -> if (isAr) "عم" else "Paternal uncle"
            "aunt_p" -> if (isAr) "عمة" else "Paternal aunt"
            "uncle_m" -> if (isAr) "خال" else "Maternal uncle"
            "aunt_m" -> if (isAr) "خالة" else "Maternal aunt"
            "gson" -> if (isAr) "حفيد" else "Grandson"
            "gdaughter" -> if (isAr) "حفيدة" else "Granddaughter"
            else -> ""
        }
    }

    fun upsertCloseFriend(
        graph: ProfileFamilyGraph,
        entry: CloseFriendEntry,
        replaceFriendId: String? = null
    ): ProfileFamilyGraph {
        val current = graph.friends.toMutableList()
        if (replaceFriendId != null) {
            val idx = current.indexOfFirst { it.id == replaceFriendId }
            if (idx >= 0) {
                current[idx] = entry
                return graph.copy(friends = current.take(5))
            }
        }
        if (current.any { it.id == entry.id }) return graph
        if (current.size >= 5) return graph
        current.add(entry)
        return graph.copy(friends = current.take(5))
    }

    fun removeCloseFriend(graph: ProfileFamilyGraph, friendId: String): ProfileFamilyGraph =
        graph.copy(friends = graph.friends.filterNot { it.id == friendId })
}
