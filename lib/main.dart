import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:url_launcher/url_launcher.dart';

const base = 'https://ilboudoregis1-maker.github.io/cns-store';
const vert = Color(0xFF0B7A5A);

String slug(String n) => n.toLowerCase().replaceAll(RegExp('[^a-z0-9]+'), '-').replaceAll(RegExp(r'^-|-$'), '');

void main() => runApp(MaterialApp(
    title: 'CNS Store',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(colorSchemeSeed: vert),
    darkTheme: ThemeData(colorSchemeSeed: vert, brightness: Brightness.dark),
    home: const Accueil()));

Widget icone(Map a, double t) => ClipRRect(
    borderRadius: BorderRadius.circular(t / 4),
    child: Image.network('$base/img/${slug(a['nom'])}-icon.jpg',
        width: t,
        height: t,
        fit: BoxFit.cover,
        errorBuilder: (c, e, s) => Container(
            width: t,
            height: t,
            color: vert,
            alignment: Alignment.center,
            child: Text(a['nom'][0], style: TextStyle(fontSize: t / 2, color: Colors.white)))));

class Accueil extends StatefulWidget {
  const Accueil({super.key});
  @override
  State<Accueil> createState() => _A();
}

class _A extends State<Accueil> {
  late Future<List> apps = charger();
  String q = '';

  Future<List> charger() async {
    final r = await http.get(Uri.parse('$base/apps.json')).timeout(const Duration(seconds: 20));
    if (r.statusCode != 200) throw Exception('${r.statusCode}');
    return jsonDecode(utf8.decode(r.bodyBytes)) as List;
  }

  Future<void> actualiser() async {
    setState(() {
      apps = charger();
    });
    await apps.catchError((_) => []);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
      body: SafeArea(
          child: Column(children: [
        Padding(
            padding: const EdgeInsets.all(12),
            child: SearchBar(
                leading: const Icon(Icons.search),
                hintText: 'Rechercher des applications',
                onChanged: (v) => setState(() => q = v.toLowerCase()))),
        Expanded(
            child: FutureBuilder<List>(
                future: apps,
                builder: (_, s) {
                  if (s.connectionState != ConnectionState.done) return const Center(child: CircularProgressIndicator());
                  if (s.hasError) return Center(child: FilledButton(onPressed: actualiser, child: const Text('Réessayer')));
                  return RefreshIndicator(
                      onRefresh: actualiser,
                      child: ListView(children: [
                        for (final a in s.data!.where((a) => '${a['nom']}'.toLowerCase().contains(q)))
                          ListTile(
                              contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                              leading: icone(a, 56),
                              title: Text(a['nom']),
                              subtitle: Text('${a['description']}\nCNS Corp'),
                              onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => Fiche(a))))
                      ]));
                }))
      ])));
}

class Fiche extends StatelessWidget {
  final Map a;
  const Fiche(this.a, {super.key});
  @override
  Widget build(BuildContext context) {
    final ok = '${a['lien']}'.startsWith('https://');
    final titres = Theme.of(context).textTheme;
    return Scaffold(
        appBar: AppBar(),
        body: ListView(padding: const EdgeInsets.all(16), children: [
          Row(children: [
            icone(a, 80),
            const SizedBox(width: 16),
            Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(a['nom'], style: titres.headlineSmall),
              const Text('CNS Corp')
            ]))
          ]),
          const SizedBox(height: 20),
          FilledButton(
              onPressed: ok ? () => launchUrl(Uri.parse(a['lien']), mode: LaunchMode.externalApplication) : null,
              child: Text(ok ? 'Installer' : 'Bientôt disponible')),
          const SizedBox(height: 20),
          SizedBox(
              height: 360,
              child: ListView(scrollDirection: Axis.horizontal, children: [
                for (var n = 1; n <= 6; n++)
                  Image.network('$base/img/${slug(a['nom'])}-$n.jpg',
                      height: 360,
                      frameBuilder: (c, child, f, sync) => Padding(padding: const EdgeInsets.only(right: 10), child: child),
                      errorBuilder: (c, e, s) => const SizedBox.shrink())
              ])),
          const SizedBox(height: 20),
          Text('À propos de l’application', style: titres.titleMedium),
          const SizedBox(height: 8),
          Text(a['description'])
        ]));
  }
}
