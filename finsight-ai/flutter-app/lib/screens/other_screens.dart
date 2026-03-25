import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:fl_chart/fl_chart.dart';
import '../services/auth_service.dart';
import '../services/transaction_service.dart';

// ── RegisterScreen ────────────────────────────────────────────────────────────
class RegisterScreen extends StatefulWidget {
  const RegisterScreen({super.key});
  @override State<RegisterScreen> createState() => _RegisterScreenState();
}
class _RegisterScreenState extends State<RegisterScreen> {
  final _key = GlobalKey<FormState>();
  final _u = TextEditingController(), _e = TextEditingController(), _p = TextEditingController();
  bool _loading = false;

  Future<void> _submit() async {
    if (!_key.currentState!.validate()) return;
    setState(() => _loading = true);
    try {
      await context.read<AuthService>().register(_u.text.trim(), _e.text.trim(), _p.text);
      if (mounted) Navigator.pushReplacementNamed(context, '/home');
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(e.toString()), backgroundColor: Colors.red));
    } finally { if (mounted) setState(() => _loading = false); }
  }

  @override Widget build(BuildContext context) => Scaffold(
    backgroundColor: const Color(0xFF0D1B2A),
    body: SafeArea(child: Center(child: SingleChildScrollView(
      padding: const EdgeInsets.all(28),
      child: Card(child: Padding(padding: const EdgeInsets.all(28), child: Form(
        key: _key, child: Column(children: [
          const Text('Create Account', style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
          const SizedBox(height: 24),
          TextFormField(controller: _u, decoration: const InputDecoration(
            labelText: 'Username', prefixIcon: Icon(Icons.person), border: OutlineInputBorder()),
            validator: (v) => (v?.length ?? 0) < 3 ? 'Min 3 characters' : null),
          const SizedBox(height: 14),
          TextFormField(controller: _e, keyboardType: TextInputType.emailAddress,
            decoration: const InputDecoration(labelText: 'Email',
              prefixIcon: Icon(Icons.email), border: OutlineInputBorder()),
            validator: (v) => v?.contains('@') == true ? null : 'Invalid email'),
          const SizedBox(height: 14),
          TextFormField(controller: _p, obscureText: true,
            decoration: const InputDecoration(labelText: 'Password',
              prefixIcon: Icon(Icons.lock), border: OutlineInputBorder()),
            validator: (v) => (v?.length ?? 0) < 6 ? 'Min 6 characters' : null),
          const SizedBox(height: 24),
          SizedBox(width: double.infinity,
            child: FilledButton(onPressed: _loading ? null : _submit,
              child: _loading ? const SizedBox(height:20,width:20,
                child: CircularProgressIndicator(strokeWidth:2,color:Colors.white))
                : const Text('Register', style: TextStyle(fontSize: 16)))),
          TextButton(onPressed: () => Navigator.pushReplacementNamed(context, '/login'),
            child: const Text('Already have an account? Sign In')),
        ]),
      ))),
    ))),
  );
}

// ── ParseSmsScreen ────────────────────────────────────────────────────────────
class ParseSmsScreen extends StatefulWidget {
  const ParseSmsScreen({super.key});
  @override State<ParseSmsScreen> createState() => _ParseSmsScreenState();
}
class _ParseSmsScreenState extends State<ParseSmsScreen> {
  final _ctrl = TextEditingController();
  bool _loading = false;
  Map<String, dynamic>? _result;

  Future<void> _parse() async {
    if (_ctrl.text.trim().isEmpty) return;
    setState(() { _loading = true; _result = null; });
    try {
      final auth = context.read<AuthService>();
      final r = await context.read<TransactionService>().parseSms(_ctrl.text.trim(), auth.token!);
      setState(() => _result = r);
      if (mounted) ScaffoldMessenger.of(context)
          .showSnackBar(const SnackBar(content: Text('✓ Parsed successfully!'),
              backgroundColor: Colors.green));
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(e.toString()), backgroundColor: Colors.red));
    } finally { if (mounted) setState(() => _loading = false); }
  }

  @override Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Parse UPI SMS')),
    body: ListView(padding: const EdgeInsets.all(16), children: [
      Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(
        crossAxisAlignment: CrossAxisAlignment.start, children: [
          const Text('Paste Bank SMS', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
          const SizedBox(height: 12),
          TextField(controller: _ctrl, maxLines: 5, decoration: const InputDecoration(
            hintText: 'Paste your bank SMS here...',
            border: OutlineInputBorder())),
          const SizedBox(height: 14),
          SizedBox(width: double.infinity, child: FilledButton.icon(
            onPressed: _loading ? null : _parse,
            icon: const Icon(Icons.bolt), label: const Text('Parse SMS'))),
        ],
      ))),
      if (_result != null) ...[
        const SizedBox(height: 16),
        Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(
          crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('Result', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
            const Divider(),
            ...[
              ['Amount',   'Rs. ${_result!['amount']?.toStringAsFixed(2)}'],
              ['Merchant', _result!['merchant']],
              ['Category', _result!['category']],
              ['Type',     _result!['transactionType']],
              ['UPI App',  _result!['upiApp']],
            ].map((row) => Padding(
              padding: const EdgeInsets.symmetric(vertical: 6),
              child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
                Text(row[0], style: const TextStyle(color: Colors.grey, fontSize: 13)),
                Text(row[1] ?? '-', style: const TextStyle(fontWeight: FontWeight.w700)),
              ]),
            )),
          ],
        ))),
      ],
    ]),
  );
}

// ── AnalyticsScreen ───────────────────────────────────────────────────────────
class AnalyticsScreen extends StatefulWidget {
  const AnalyticsScreen({super.key});
  @override State<AnalyticsScreen> createState() => _AnalyticsScreenState();
}
class _AnalyticsScreenState extends State<AnalyticsScreen> {
  Map<String, dynamic> _catData = {};
  List<dynamic> _dailyData = [];
  bool _loading = true;

  @override void initState() { super.initState(); _load(); }

  Future<void> _load() async {
    final auth = context.read<AuthService>();
    final svc  = context.read<TransactionService>();
    final c = await svc.fetchCategorySpend(auth.token!);
    final d = await svc.fetchDailySpend(auth.token!);
    setState(() { _catData = c; _dailyData = d; _loading = false; });
  }

  @override Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Analytics')),
    body: _loading ? const Center(child: CircularProgressIndicator())
        : ListView(padding: const EdgeInsets.all(16), children: [
      if (_catData.isNotEmpty) ...[
        const Text('Category Breakdown', style: TextStyle(fontSize:16,fontWeight:FontWeight.w700)),
        const SizedBox(height:12),
        SizedBox(height: 220, child: PieChart(PieChartData(
          sections: _catData.entries.toList().asMap().entries.map((e) {
            final colors=[Colors.blue,Colors.green,Colors.orange,Colors.purple,Colors.teal,Colors.red];
            return PieChartSectionData(color: colors[e.key % colors.length],
              value: (e.value.value as num).toDouble(), title: e.value.key, radius: 90,
              titleStyle: const TextStyle(fontSize:10,color:Colors.white,fontWeight:FontWeight.bold));
          }).toList(),
        ))),
        const SizedBox(height: 16),
      ],
      if (_dailyData.isNotEmpty) ...[
        const Text('Daily Spend (Last 30 Days)',
            style: TextStyle(fontSize:16,fontWeight:FontWeight.w700)),
        const SizedBox(height:12),
        SizedBox(height: 200, child: BarChart(BarChartData(
          barGroups: _dailyData.asMap().entries.map((e) =>
            BarChartGroupData(x: e.key, barRods: [
              BarChartRodData(toY: (e.value['total'] as num).toDouble(),
                  color: Colors.blue, width: 12, borderRadius: BorderRadius.circular(4)),
            ])).toList(),
          titlesData: FlTitlesData(show: false),
          gridData: FlGridData(show: false),
          borderData: FlBorderData(show: false),
        ))),
      ],
    ]),
  );
}

// ── NotificationsScreen ───────────────────────────────────────────────────────
class NotificationsScreen extends StatefulWidget {
  const NotificationsScreen({super.key});
  @override State<NotificationsScreen> createState() => _NotificationsScreenState();
}
class _NotificationsScreenState extends State<NotificationsScreen> {
  List<dynamic> _notifs = [];
  bool _loading = true;

  @override void initState() { super.initState(); _load(); }

  Future<void> _load() async {
    final auth = context.read<AuthService>();
    final n = await context.read<TransactionService>().fetchNotifications(auth.token!);
    setState(() { _notifs = n; _loading = false; });
  }

  @override Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Alerts & Notifications')),
    body: _loading ? const Center(child: CircularProgressIndicator())
        : _notifs.isEmpty
          ? const Center(child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
              Icon(Icons.notifications_none, size:64, color:Colors.grey),
              SizedBox(height:12),
              Text('No alerts yet', style: TextStyle(color: Colors.grey)),
            ]))
          : ListView.builder(
              padding: const EdgeInsets.all(12),
              itemCount: _notifs.length,
              itemBuilder: (_, i) {
                final n = _notifs[i];
                return Card(child: ListTile(
                  leading: CircleAvatar(
                    backgroundColor: n['type'] == 'ANOMALY'
                        ? Colors.red[50] : Colors.blue[50],
                    child: Icon(n['type'] == 'ANOMALY' ? Icons.warning_amber
                        : Icons.info_outline,
                        color: n['type'] == 'ANOMALY' ? Colors.red : Colors.blue),
                  ),
                  title: Text(n['message'] ?? '', style: const TextStyle(fontSize: 13)),
                  subtitle: Text(n['type'] ?? '', style: const TextStyle(fontSize: 11, color: Colors.grey)),
                  trailing: n['isRead'] == false
                      ? const Icon(Icons.circle, color: Colors.blue, size: 10) : null,
                ));
              }),
  );
}
