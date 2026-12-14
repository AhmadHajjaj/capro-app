import 'scan_page.dart';

enum DocKind { document, idCard, passport, merged, template }

class ScanDoc {
  ScanDoc({
    required this.id,
    required this.title,
    required this.createdAt,
    required this.pages,
    this.kind = DocKind.document,
    this.text,
  });

  final String id;
  String title;
  final DateTime createdAt;
  final List<ScanPage> pages;
  final DocKind kind;

  // نص القراءة الآلية
  String? text;

  String? get cover => pages.isEmpty ? null : pages.first.output;

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'createdAt': createdAt.toIso8601String(),
        'kind': kind.name,
        'text': text,
        'pages': pages.map((p) => p.toJson()).toList(),
      };

  factory ScanDoc.fromJson(Map<String, dynamic> j) => ScanDoc(
        id: j['id'] as String,
        title: j['title'] as String,
        createdAt: DateTime.parse(j['createdAt'] as String),
        kind: DocKind.values.byName(j['kind'] as String? ?? 'document'),
        text: j['text'] as String?,
        pages: (j['pages'] as List)
            .map((e) => ScanPage.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}
