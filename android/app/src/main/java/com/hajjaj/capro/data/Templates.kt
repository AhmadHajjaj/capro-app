package com.hajjaj.capro.data

data class TemplateSlot(val label: String, val mode: ScanMode = ScanMode.Document)

data class DocTemplate(val id: String, val title: String, val slots: List<TemplateSlot>)

// القوالب
val templates = listOf(
    DocTemplate(
        "civil-id", "تجديد البطاقة المدنية", listOf(
            TemplateSlot("البطاقة المدنية الحالية", ScanMode.IdCard),
            TemplateSlot("جواز السفر", ScanMode.Passport),
            TemplateSlot("صورة شخصية"),
        )
    ),
    DocTemplate(
        "residency", "تجديد الإقامة", listOf(
            TemplateSlot("جواز السفر", ScanMode.Passport),
            TemplateSlot("البطاقة المدنية", ScanMode.IdCard),
            TemplateSlot("عقد العمل"),
            TemplateSlot("شهادة راتب"),
        )
    ),
    DocTemplate(
        "loan", "طلب تمويل", listOf(
            TemplateSlot("البطاقة المدنية", ScanMode.IdCard),
            TemplateSlot("شهادة راتب"),
            TemplateSlot("كشف حساب"),
        )
    ),
    DocTemplate(
        "school", "تسجيل مدرسة", listOf(
            TemplateSlot("شهادة الميلاد"),
            TemplateSlot("البطاقة المدنية للطالب", ScanMode.IdCard),
            TemplateSlot("البطاقة المدنية لولي الأمر", ScanMode.IdCard),
            TemplateSlot("آخر شهادة دراسية"),
        )
    ),
)
