import '../services/scanner.dart';

class TemplateSlot {
  const TemplateSlot(this.label, [this.mode = ScanMode.document]);

  final String label;
  final ScanMode mode;
}

class DocTemplate {
  const DocTemplate({required this.id, required this.title, required this.slots});

  final String id;
  final String title;
  final List<TemplateSlot> slots;
}

// القوالب
const templates = <DocTemplate>[
  DocTemplate(
    id: 'civil-id',
    title: 'تجديد البطاقة المدنية',
    slots: [
      TemplateSlot('البطاقة المدنية الحالية', ScanMode.idCard),
      TemplateSlot('جواز السفر', ScanMode.passport),
      TemplateSlot('صورة شخصية'),
    ],
  ),
  DocTemplate(
    id: 'residency',
    title: 'تجديد الإقامة',
    slots: [
      TemplateSlot('جواز السفر', ScanMode.passport),
      TemplateSlot('البطاقة المدنية', ScanMode.idCard),
      TemplateSlot('عقد العمل'),
      TemplateSlot('شهادة راتب'),
    ],
  ),
  DocTemplate(
    id: 'loan',
    title: 'طلب تمويل',
    slots: [
      TemplateSlot('البطاقة المدنية', ScanMode.idCard),
      TemplateSlot('شهادة راتب'),
      TemplateSlot('كشف حساب'),
    ],
  ),
  DocTemplate(
    id: 'school',
    title: 'تسجيل مدرسة',
    slots: [
      TemplateSlot('شهادة الميلاد'),
      TemplateSlot('البطاقة المدنية للطالب', ScanMode.idCard),
      TemplateSlot('البطاقة المدنية لولي الأمر', ScanMode.idCard),
      TemplateSlot('آخر شهادة دراسية'),
    ],
  ),
];
