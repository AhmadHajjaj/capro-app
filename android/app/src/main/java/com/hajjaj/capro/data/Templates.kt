package com.hajjaj.capro.data

data class TemplateSlot(val label: String, val mode: ScanMode = ScanMode.Document)

data class DocTemplate(val id: String, val title: String, val slots: List<TemplateSlot>)

// القوالب: أسماء عامة تنفع في أي مكان
val templates = listOf(
    DocTemplate(
        "gov", "معاملة حكومية", listOf(
            TemplateSlot("الهوية", ScanMode.IdCard),
            TemplateSlot("صورة شخصية"),
            TemplateSlot("مستند داعم"),
        )
    ),
    DocTemplate(
        "loan", "طلب تمويل", listOf(
            TemplateSlot("الهوية", ScanMode.IdCard),
            TemplateSlot("شهادة راتب"),
            TemplateSlot("كشف حساب"),
        )
    ),
    DocTemplate(
        "rent", "عقد إيجار", listOf(
            TemplateSlot("هوية المستأجر", ScanMode.IdCard),
            TemplateSlot("العقد"),
            TemplateSlot("إيصال الدفع"),
        )
    ),
    DocTemplate(
        "school", "تسجيل مدرسة", listOf(
            TemplateSlot("شهادة الميلاد"),
            TemplateSlot("هوية الطالب", ScanMode.IdCard),
            TemplateSlot("هوية ولي الأمر", ScanMode.IdCard),
            TemplateSlot("آخر شهادة دراسية"),
        )
    ),
)
