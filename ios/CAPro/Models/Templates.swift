import Foundation

struct TemplateSlot: Hashable {
    let label: String
    var mode: ScanMode = .document
}

struct DocTemplate: Hashable, Identifiable {
    let id: String
    let title: String
    let slots: [TemplateSlot]
}

// القوالب
extension DocTemplate {
    static let all: [DocTemplate] = [
        DocTemplate(id: "civil-id", title: "تجديد البطاقة المدنية", slots: [
            TemplateSlot(label: "البطاقة المدنية الحالية", mode: .idCard),
            TemplateSlot(label: "جواز السفر", mode: .passport),
            TemplateSlot(label: "صورة شخصية"),
        ]),
        DocTemplate(id: "residency", title: "تجديد الإقامة", slots: [
            TemplateSlot(label: "جواز السفر", mode: .passport),
            TemplateSlot(label: "البطاقة المدنية", mode: .idCard),
            TemplateSlot(label: "عقد العمل"),
            TemplateSlot(label: "شهادة راتب"),
        ]),
        DocTemplate(id: "loan", title: "طلب تمويل", slots: [
            TemplateSlot(label: "البطاقة المدنية", mode: .idCard),
            TemplateSlot(label: "شهادة راتب"),
            TemplateSlot(label: "كشف حساب"),
        ]),
        DocTemplate(id: "school", title: "تسجيل مدرسة", slots: [
            TemplateSlot(label: "شهادة الميلاد"),
            TemplateSlot(label: "البطاقة المدنية للطالب", mode: .idCard),
            TemplateSlot(label: "البطاقة المدنية لولي الأمر", mode: .idCard),
            TemplateSlot(label: "آخر شهادة دراسية"),
        ]),
    ]
}
