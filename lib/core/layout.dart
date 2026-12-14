import 'package:flutter/widgets.dart';

// الآيباد والشاشات العريضة
extension Layout on BuildContext {
  double get width => MediaQuery.sizeOf(this).width;
  bool get isWide => width >= 700;

  int get gridColumns {
    if (width >= 1100) return 5;
    if (width >= 700) return 4;
    return 2;
  }
}
