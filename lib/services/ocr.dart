import 'package:flutter_tesseract_ocr/flutter_tesseract_ocr.dart';

// قراءة النص العربي والإنجليزي على الجهاز
class Ocr {
  static Future<String> read(String path) async {
    final text = await FlutterTesseractOcr.extractText(
      path,
      language: 'ara+eng',
      args: {
        'psm': '3',
        'preserve_interword_spaces': '1',
      },
    );
    return _clean(text);
  }

  static String _clean(String raw) => raw
      .replaceAll('\r', '')
      .replaceAll(RegExp(r'[ \t]+\n'), '\n')
      .replaceAll(RegExp(r'\n{3,}'), '\n\n')
      .trim();
}
