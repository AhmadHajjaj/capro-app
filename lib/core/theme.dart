import 'package:flutter/material.dart';

// ألوان الهوية
class Brand {
  static const ink = Color(0xFF0B0E14);
  static const surface = Color(0xFF121722);
  static const raised = Color(0xFF1A2030);
  static const line = Color(0xFF222936);
  static const gold = Color(0xFFF2B544);
  static const teal = Color(0xFF3CC9B8);
  static const text = Color(0xFFF3F5F9);
  static const muted = Color(0xFFAEB6C6);
  static const danger = Color(0xFFFF6B6B);
}

ThemeData buildTheme() {
  const scheme = ColorScheme.dark(
    primary: Brand.gold,
    onPrimary: Brand.ink,
    secondary: Brand.teal,
    onSecondary: Brand.ink,
    surface: Brand.surface,
    onSurface: Brand.text,
    error: Brand.danger,
    outline: Brand.line,
  );

  final base = ThemeData(
    useMaterial3: true,
    colorScheme: scheme,
    fontFamily: 'Plex',
    scaffoldBackgroundColor: Brand.ink,
  );

  return base.copyWith(
    appBarTheme: const AppBarTheme(
      backgroundColor: Brand.ink,
      foregroundColor: Brand.text,
      elevation: 0,
      scrolledUnderElevation: 0,
      centerTitle: false,
      titleTextStyle: TextStyle(fontFamily: 'Plex', fontSize: 20, fontWeight: FontWeight.w700, color: Brand.text),
    ),
    cardTheme: CardThemeData(
      color: Brand.surface,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(20),
        side: const BorderSide(color: Brand.line),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        minimumSize: const Size(0, 52),
        textStyle: const TextStyle(fontFamily: 'Plex', fontWeight: FontWeight.w700, fontSize: 15),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(0, 52),
        foregroundColor: Brand.text,
        side: const BorderSide(color: Brand.line),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
    ),
    navigationBarTheme: NavigationBarThemeData(
      backgroundColor: const Color(0xFF10141C),
      indicatorColor: Brand.gold.withValues(alpha: 0.16),
      labelTextStyle: WidgetStateProperty.all(
        const TextStyle(fontFamily: 'Plex', fontSize: 12, fontWeight: FontWeight.w600),
      ),
    ),
    navigationRailTheme: NavigationRailThemeData(
      backgroundColor: const Color(0xFF10141C),
      indicatorColor: Brand.gold.withValues(alpha: 0.16),
      selectedIconTheme: const IconThemeData(color: Brand.gold),
      unselectedIconTheme: const IconThemeData(color: Brand.muted),
    ),
    bottomSheetTheme: const BottomSheetThemeData(
      backgroundColor: Brand.surface,
      showDragHandle: true,
    ),
    snackBarTheme: const SnackBarThemeData(behavior: SnackBarBehavior.floating),
    pageTransitionsTheme: const PageTransitionsTheme(builders: {
      TargetPlatform.iOS: CupertinoPageTransitionsBuilder(),
      TargetPlatform.android: FadeForwardsPageTransitionsBuilder(),
    }),
  );
}
