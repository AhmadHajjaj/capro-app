import 'package:cunning_document_scanner/cunning_document_scanner.dart';
import 'package:file_picker/file_picker.dart';

// أوضاع المسح
enum ScanMode {
  document('مستند', 'صفحة أو أكثر مع قص تلقائي'),
  idCard('بطاقة مدنية', 'الوجهين في صفحة وحدة'),
  passport('جواز سفر', 'صفحة البيانات بحجم A4'),
  text('قراءة نص', 'صوّر ثم انسخ النص');

  const ScanMode(this.label, this.hint);
  final String label;
  final String hint;

  int get maxPages => switch (this) {
        ScanMode.document => 30,
        ScanMode.idCard => 2,
        ScanMode.passport => 1,
        ScanMode.text => 1,
      };
}

class Scanner {
  // الكاميرا مع كشف الحواف
  static Future<List<String>> camera(ScanMode mode) async {
    final paths = await CunningDocumentScanner.getPictures(noOfPages: mode.maxPages);
    return paths ?? const [];
  }

  // استيراد صور أو PDF من الملفات
  static Future<List<String>> pick({bool allowPdf = true}) async {
    final files = await FilePicker.pickFiles(
      type: FileType.custom,
      allowMultiple: true,
      allowedExtensions: ['jpg', 'jpeg', 'png', if (allowPdf) 'pdf'],
    );
    return files.map((f) => f.path).whereType<String>().toList();
  }
}
