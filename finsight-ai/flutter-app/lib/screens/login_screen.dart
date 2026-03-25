import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../services/auth_service.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});
  @override State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _idCtrl  = TextEditingController();
  final _pwCtrl  = TextEditingController();
  bool _loading = false, _obscure = true;

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _loading = true);
    try {
      await context.read<AuthService>().login(_idCtrl.text.trim(), _pwCtrl.text);
      if (mounted) Navigator.pushReplacementNamed(context, '/home');
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.toString()), backgroundColor: Colors.red));
    } finally { if (mounted) setState(() => _loading = false); }
  }

  @override Widget build(BuildContext context) => Scaffold(
    backgroundColor: const Color(0xFF0D1B2A),
    body: SafeArea(child: Center(child: SingleChildScrollView(
      padding: const EdgeInsets.all(28),
      child: Card(child: Padding(padding: const EdgeInsets.all(28), child: Form(
        key: _formKey,
        child: Column(children: [
          const CircleAvatar(radius: 30, backgroundColor: Color(0xFF1E88E5),
            child: Text('F', style: TextStyle(fontSize: 28, color: Colors.white, fontWeight: FontWeight.w900))),
          const SizedBox(height: 16),
          const Text('Sign In', style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
          const SizedBox(height: 24),
          TextFormField(controller: _idCtrl, decoration: const InputDecoration(
            labelText: 'Username or Email', prefixIcon: Icon(Icons.person),
            border: OutlineInputBorder())),
          const SizedBox(height: 16),
          TextFormField(controller: _pwCtrl, obscureText: _obscure,
            decoration: InputDecoration(labelText: 'Password',
              prefixIcon: const Icon(Icons.lock), border: const OutlineInputBorder(),
              suffixIcon: IconButton(icon: Icon(_obscure ? Icons.visibility : Icons.visibility_off),
                onPressed: () => setState(() => _obscure = !_obscure)))),
          const SizedBox(height: 24),
          SizedBox(width: double.infinity,
            child: FilledButton(onPressed: _loading ? null : _submit,
              child: _loading ? const SizedBox(height:20,width:20,
                child: CircularProgressIndicator(strokeWidth:2,color:Colors.white))
                : const Text('Sign In', style: TextStyle(fontSize: 16)))),
          const SizedBox(height: 16),
          TextButton(onPressed: () => Navigator.pushReplacementNamed(context, '/register'),
            child: const Text("Don't have an account? Register")),
        ]),
      ))),
    ))),
  );
}
