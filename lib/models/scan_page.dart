// الفلاتر
enum PageFilter {
  original('الأصلي'),
  enhanced('محسّن'),
  gray('رمادي'),
  mono('أبيض وأسود'),
  vivid('ألوان زاهية');

  const PageFilter(this.label);
  final String label;
}

// موضع التوقيع أو الختم
enum StampSpot {
  bottomRight('أسفل يمين'),
  bottomCenter('أسفل الوسط'),
  bottomLeft('أسفل يسار');

  const StampSpot(this.label);
  final String label;
}

class Stamp {
  const Stamp({required this.path, required this.spot, this.scale = 0.28});

  final String path;
  final StampSpot spot;
  final double scale;

  Map<String, dynamic> toJson() => {'path': path, 'spot': spot.name, 'scale': scale};

  factory Stamp.fromJson(Map<String, dynamic> j) => Stamp(
        path: j['path'] as String,
        spot: StampSpot.values.byName(j['spot'] as String),
        scale: (j['scale'] as num?)?.toDouble() ?? 0.28,
      );
}

// صفحة: الأصل يبقى كما هو والتعديلات تُطبّق فوقه
class ScanPage {
  ScanPage({
    required this.original,
    required this.output,
    this.filter = PageFilter.enhanced,
    this.turns = 0,
    List<Stamp>? stamps,
  }) : stamps = stamps ?? [];

  final String original;
  String output;
  PageFilter filter;
  int turns;
  final List<Stamp> stamps;

  ScanPage copy() => ScanPage(
        original: original,
        output: output,
        filter: filter,
        turns: turns,
        stamps: List.of(stamps),
      );

  Map<String, dynamic> toJson() => {
        'original': original,
        'output': output,
        'filter': filter.name,
        'turns': turns,
        'stamps': stamps.map((s) => s.toJson()).toList(),
      };

  factory ScanPage.fromJson(Map<String, dynamic> j) => ScanPage(
        original: j['original'] as String,
        output: j['output'] as String,
        filter: PageFilter.values.byName(j['filter'] as String? ?? 'enhanced'),
        turns: j['turns'] as int? ?? 0,
        stamps: (j['stamps'] as List? ?? [])
            .map((e) => Stamp.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList(),
      );
}
