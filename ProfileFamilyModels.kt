package com.example.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Spatial place shortcut (`مدينتي`, `ولايتي`, `دولتي`, `قارتي`) rendered in the Profile shortcuts strip.
 */
data class ProfilePlaceShortcut(
    val id: String,
    val type: String, // "city" | "state" | "country" | "continent"
    val nameAr: String,
    val nameEn: String
) {
    fun label(language: AppLanguage): String =
        if (language == AppLanguage.AR) nameAr.ifBlank { nameEn } else nameEn.ifBlank { nameAr }
}

/**
 * A real person node inside a user's family tree or close-friends graph.
 */
data class FamilyPersonNode(
    val id: String,
    val name: String,
    val photoBase64: String = "",
    val initials: String = "",
    val gender: String = "m", // "m" | "f"
    val fatherId: String? = null,
    val motherId: String? = null,
    val born: String = "",
    val isPrivate: Boolean = false,
    val linkedUserId: String = "",
    val titleLabelAr: String = "",
    val titleLabelEn: String = "",
    val titleKind: String = "achievement", // historical | achievement | scientific | institution | geo | time
    val titleTier: String = "gold", // legend | gold | emerald | silver
    val titleIcon: String = "trophy",
    val titleDate: String = "",
    val titleRank: Int? = null,
    val titleHearts: Int = 0
) {
    val hasTitle: Boolean
        get() = titleLabelAr.isNotBlank() || titleLabelEn.isNotBlank()

    fun titleLabel(language: AppLanguage): String =
        if (language == AppLanguage.AR) titleLabelAr.ifBlank { titleLabelEn } else titleLabelEn.ifBlank { titleLabelAr }
}

/**
 * Confirmed or pending marriage/engagement/partner union between two family people.
 */
data class FamilyUnion(
    val id: String,
    val a: String,
    val b: String,
    val type: String = "marriage", // "marriage" | "engagement" | "partner"
    val status: String = "confirmed", // "confirmed" | "pending"
    val isPublic: Boolean = true,
    val order: Int = 0
)

/**
 * Close friend entry (max 5 slots per account).
 */
data class CloseFriendEntry(
    val id: String,
    val name: String,
    val photoBase64: String = "",
    val initials: String = "",
    val status: String = "accepted", // "accepted" | "pending"
    val linkedUserId: String = "",
    val titleLabelAr: String = "",
    val titleLabelEn: String = "",
    val titleTier: String = "gold",
    val titleKind: String = "achievement",
    val titleIcon: String = "trophy",
    val titleDate: String = "",
    val titleHearts: Int = 0
) {
    val hasTitle: Boolean
        get() = titleLabelAr.isNotBlank() || titleLabelEn.isNotBlank()

    fun titleLabel(language: AppLanguage): String =
        if (language == AppLanguage.AR) titleLabelAr.ifBlank { titleLabelEn } else titleLabelEn.ifBlank { titleLabelAr }
}

/**
 * Optional profile pet card.
 */
data class ProfilePet(
    val name: String = "",
    val species: String = "",
    val photoBase64: String = ""
) {
    val isPresent: Boolean
        get() = name.isNotBlank() || species.isNotBlank() || photoBase64.isNotBlank()
}

/**
 * Incoming relationship confirmation request (owner-only actions: Accept / Decline).
 */
data class FamilyRelationRequest(
    val id: String,
    val fromId: String,
    val fromName: String,
    val fromPhotoBase64: String = "",
    val relationKey: String,
    val relationLabelAr: String,
    val relationLabelEn: String,
    val gender: String = "m"
) {
    fun relationLabel(language: AppLanguage): String =
        if (language == AppLanguage.AR) relationLabelAr.ifBlank { relationLabelEn } else relationLabelEn.ifBlank { relationLabelAr }
}

/**
 * Complete persistent profile extension graph (Family Tree, Close Friends, Pet, and Place Shortcuts).
 */
data class ProfileFamilyGraph(
    val userId: String = "",
    val familyId: String = "",
    val familyNameAr: String = "",
    val familyNameEn: String = "",
    val places: List<ProfilePlaceShortcut> = emptyList(),
    val people: List<FamilyPersonNode> = emptyList(),
    val unions: List<FamilyUnion> = emptyList(),
    val friends: List<CloseFriendEntry> = emptyList(),
    val pet: ProfilePet? = null,
    val requests: List<FamilyRelationRequest> = emptyList()
) {
    fun familyName(language: AppLanguage): String =
        if (language == AppLanguage.AR) familyNameAr.ifBlank { familyNameEn } else familyNameEn.ifBlank { familyNameAr }

    fun toPayloadJson(): String {
        val root = JSONObject()
        val placesArr = JSONArray()
        places.forEach { p ->
            placesArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("type", p.type)
                    put("nameAr", p.nameAr)
                    put("nameEn", p.nameEn)
                }
            )
        }
        root.put("places", placesArr)

        val peopleArr = JSONArray()
        people.forEach { p ->
            peopleArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("photoBase64", p.photoBase64)
                    put("initials", p.initials)
                    put("gender", p.gender)
                    if (!p.fatherId.isNullOrBlank()) put("fatherId", p.fatherId)
                    if (!p.motherId.isNullOrBlank()) put("motherId", p.motherId)
                    put("born", p.born)
                    put("isPrivate", p.isPrivate)
                    put("linkedUserId", p.linkedUserId)
                    put("titleLabelAr", p.titleLabelAr)
                    put("titleLabelEn", p.titleLabelEn)
                    put("titleKind", p.titleKind)
                    put("titleTier", p.titleTier)
                    put("titleIcon", p.titleIcon)
                    put("titleDate", p.titleDate)
                    if (p.titleRank != null) put("titleRank", p.titleRank)
                    put("titleHearts", p.titleHearts)
                }
            )
        }
        root.put("people", peopleArr)

        val unionsArr = JSONArray()
        unions.forEach { u ->
            unionsArr.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("a", u.a)
                    put("b", u.b)
                    put("type", u.type)
                    put("status", u.status)
                    put("isPublic", u.isPublic)
                    put("order", u.order)
                }
            )
        }
        root.put("unions", unionsArr)

        val friendsArr = JSONArray()
        friends.take(5).forEach { f ->
            friendsArr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("photoBase64", f.photoBase64)
                    put("initials", f.initials)
                    put("status", f.status)
                    put("linkedUserId", f.linkedUserId)
                    put("titleLabelAr", f.titleLabelAr)
                    put("titleLabelEn", f.titleLabelEn)
                    put("titleTier", f.titleTier)
                    put("titleKind", f.titleKind)
                    put("titleIcon", f.titleIcon)
                    put("titleDate", f.titleDate)
                    put("titleHearts", f.titleHearts)
                }
            )
        }
        root.put("friends", friendsArr)

        if (pet != null && pet.isPresent) {
            root.put(
                "pet",
                JSONObject().apply {
                    put("name", pet.name)
                    put("species", pet.species)
                    put("photoBase64", pet.photoBase64)
                }
            )
        }

        val reqArr = JSONArray()
        requests.forEach { r ->
            reqArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("fromId", r.fromId)
                    put("fromName", r.fromName)
                    put("fromPhotoBase64", r.fromPhotoBase64)
                    put("relationKey", r.relationKey)
                    put("relationLabelAr", r.relationLabelAr)
                    put("relationLabelEn", r.relationLabelEn)
                    put("gender", r.gender)
                }
            )
        }
        root.put("requests", reqArr)
        return root.toString()
    }

    companion object {
        fun fromPayloadJson(
            userId: String,
            familyId: String,
            familyNameAr: String,
            familyNameEn: String,
            json: String
        ): ProfileFamilyGraph {
            if (json.isBlank()) {
                return ProfileFamilyGraph(
                    userId = userId,
                    familyId = familyId,
                    familyNameAr = familyNameAr,
                    familyNameEn = familyNameEn
                )
            }
            return runCatching {
                val root = JSONObject(json)
                val places = buildList {
                    val arr = root.optJSONArray("places") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        val type = o.optString("type")
                        if (id.isNotBlank() && type.isNotBlank()) {
                            add(
                                ProfilePlaceShortcut(
                                    id = id,
                                    type = type,
                                    nameAr = o.optString("nameAr"),
                                    nameEn = o.optString("nameEn")
                                )
                            )
                        }
                    }
                }
                val people = buildList {
                    val arr = root.optJSONArray("people") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        if (id.isBlank()) continue
                        add(
                            FamilyPersonNode(
                                id = id,
                                name = o.optString("name"),
                                photoBase64 = o.optString("photoBase64"),
                                initials = o.optString("initials"),
                                gender = o.optString("gender", "m"),
                                fatherId = o.optString("fatherId").takeIf { it.isNotBlank() },
                                motherId = o.optString("motherId").takeIf { it.isNotBlank() },
                                born = o.optString("born"),
                                isPrivate = o.optBoolean("isPrivate", false),
                                linkedUserId = o.optString("linkedUserId"),
                                titleLabelAr = o.optString("titleLabelAr"),
                                titleLabelEn = o.optString("titleLabelEn"),
                                titleKind = o.optString("titleKind", "achievement"),
                                titleTier = o.optString("titleTier", "gold"),
                                titleIcon = o.optString("titleIcon", "trophy"),
                                titleDate = o.optString("titleDate"),
                                titleRank = if (o.has("titleRank") && !o.isNull("titleRank")) o.optInt("titleRank") else null,
                                titleHearts = o.optInt("titleHearts", 0)
                            )
                        )
                    }
                }
                val unions = buildList {
                    val arr = root.optJSONArray("unions") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        val a = o.optString("a")
                        val b = o.optString("b")
                        if (id.isNotBlank() && a.isNotBlank() && b.isNotBlank()) {
                            add(
                                FamilyUnion(
                                    id = id,
                                    a = a,
                                    b = b,
                                    type = o.optString("type", "marriage"),
                                    status = o.optString("status", "confirmed"),
                                    isPublic = o.optBoolean("isPublic", true),
                                    order = o.optInt("order", 0)
                                )
                            )
                        }
                    }
                }
                val friends = buildList {
                    val arr = root.optJSONArray("friends") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        if (id.isBlank()) continue
                        add(
                            CloseFriendEntry(
                                id = id,
                                name = o.optString("name"),
                                photoBase64 = o.optString("photoBase64"),
                                initials = o.optString("initials"),
                                status = o.optString("status", "accepted"),
                                linkedUserId = o.optString("linkedUserId"),
                                titleLabelAr = o.optString("titleLabelAr"),
                                titleLabelEn = o.optString("titleLabelEn"),
                                titleTier = o.optString("titleTier", "gold"),
                                titleKind = o.optString("titleKind", "achievement"),
                                titleIcon = o.optString("titleIcon", "trophy"),
                                titleDate = o.optString("titleDate"),
                                titleHearts = o.optInt("titleHearts", 0)
                            )
                        )
                    }
                }
                val pet = root.optJSONObject("pet")?.let { po ->
                    ProfilePet(
                        name = po.optString("name"),
                        species = po.optString("species"),
                        photoBase64 = po.optString("photoBase64")
                    ).takeIf { it.isPresent }
                }
                val requests = buildList {
                    val arr = root.optJSONArray("requests") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        if (id.isBlank()) continue
                        add(
                            FamilyRelationRequest(
                                id = id,
                                fromId = o.optString("fromId"),
                                fromName = o.optString("fromName"),
                                fromPhotoBase64 = o.optString("fromPhotoBase64"),
                                relationKey = o.optString("relationKey"),
                                relationLabelAr = o.optString("relationLabelAr"),
                                relationLabelEn = o.optString("relationLabelEn"),
                                gender = o.optString("gender", "m")
                            )
                        )
                    }
                }
                ProfileFamilyGraph(
                    userId = userId,
                    familyId = familyId,
                    familyNameAr = familyNameAr,
                    familyNameEn = familyNameEn,
                    places = places,
                    people = people,
                    unions = unions,
                    friends = friends,
                    pet = pet,
                    requests = requests
                )
            }.getOrElse {
                ProfileFamilyGraph(
                    userId = userId,
                    familyId = familyId,
                    familyNameAr = familyNameAr,
                    familyNameEn = familyNameEn
                )
            }
        }
    }
}
