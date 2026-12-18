package org.apwlabs.krypton.data

import org.apwlabs.krypton.crypto.IdRules.Type

enum class FieldKind { Text, Date, Multiline }

class IdField(val key: String, val label: String, val kind: FieldKind = FieldKind.Text)

object IdTemplates {
    private val name = IdField("name", "Full name")
    private val dob = IdField("dob", "Date of birth", FieldKind.Date)
    private val address = IdField("address", "Address", FieldKind.Multiline)
    private val notes = IdField("notes", "Notes", FieldKind.Multiline)

    fun fields(type: Type): List<IdField> = when (type) {
        Type.AADHAAR -> listOf(
            name,
            IdField("number", "Aadhaar number"),
            dob,
            IdField("gender", "Gender"),
            address,
            notes
        )

        Type.PAN -> listOf(
            name, IdField("number", "PAN"), IdField("father", "Father's name"), dob, notes
        )

        Type.LICENCE -> listOf(
            name,
            IdField("number", "Licence number"),
            dob,
            IdField("valid", "Valid till", FieldKind.Date),
            IdField("classes", "Vehicle classes"),
            address,
            notes
        )

        Type.PASSPORT -> listOf(
            name,
            IdField("number", "Passport number"),
            dob,
            IdField("issued", "Date of issue", FieldKind.Date),
            IdField("expiry", "Date of expiry", FieldKind.Date),
            IdField("place", "Place of issue"),
            notes
        )

        Type.VOTER -> listOf(
            name,
            IdField("number", "EPIC number"),
            IdField("relative", "Father's or husband's name"),
            dob,
            address,
            notes
        )

        Type.OTHER -> listOf(
            name,
            IdField("number", "ID number"),
            IdField("issuer", "Issued by"),
            IdField("expiry", "Valid till", FieldKind.Date),
            notes
        )
    }

    val types: List<Type> = Type.entries
}