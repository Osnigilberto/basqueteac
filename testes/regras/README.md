# Testes das regras do Firestore

Rodam o `firestore.rules` da raiz no emulador local (nada vai para o Firebase de verdade).

```powershell
cd testes/regras
npm.cmd install
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'   # emulador precisa de Java 11+
npm.cmd test
```

Ao mudar o `firestore.rules`, rode os testes antes de publicar no Console.
O teste do catálogo (`testes/catalogo`) não precisa de nada: `node --test testes/catalogo`.
