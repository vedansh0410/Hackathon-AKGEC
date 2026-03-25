// ── splash_screen.dart ────────────────────────────────────────────────────────
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../services/auth_service.dart';

class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});
  @override State<SplashScreen> createState() => _SplashScreenState();
}
class _SplashScreenState extends State<SplashScreen> {
  @override void initState() {
    super.initState();
    _check();
  }
  Future<void> _check() async {
    final auth = context.read<AuthService>();
    await auth.loadFromPrefs();
    await Future.delayed(const Duration(seconds: 1));
    if (!mounted) return;
    Navigator.pushReplacementNamed(context, auth.isLoggedIn ? '/home' : '/login');
  }
  @override Widget build(BuildContext context) => Scaffold(
    backgroundColor: const Color(0xFF0D1B2A),
    body: const Center(child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
      CircleAvatar(radius: 40, backgroundColor: Color(0xFF1E88E5),
        child: Text('F', style: TextStyle(fontSize: 40, color: Colors.white, fontWeight: FontWeight.w900))),
      SizedBox(height: 16),
      Text('FinSight AI', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w800, color: Colors.white)),
      SizedBox(height: 8),
      Text('AI-Powered Financial Assistant', style: TextStyle(color: Color(0xFF90CAF9))),
      SizedBox(height: 40),
      CircularProgressIndicator(color: Color(0xFF1E88E5)),
    ])),
  );
}
