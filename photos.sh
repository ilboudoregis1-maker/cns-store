#!/usr/bin/env bash
# bash photos.sh "Nom" icone.jpg capture1.jpg capture2.jpg ... (6 captures au plus)
set -e
[ $# -ge 2 ] || { echo 'Usage : bash photos.sh "Nom" icone capture1 capture2...'; exit 1; }
for f in "${@:2}"; do [ -f "$f" ] || { echo "Introuvable : $f"; exit 1; }; done
S=$(echo "$1" | tr 'A-Z' 'a-z' | tr -cs 'a-z0-9' '-' | sed 's/^-//;s/-$//')
cd ~/cns-store
rm -f img/$S-icon.jpg img/$S-[1-6].jpg
cp "$2" "img/$S-icon.jpg"
shift 2
n=1
for f in "$@"; do [ $n -le 6 ] || break; cp "$f" "img/$S-$n.jpg"; n=$((n+1)); done
bash alleger.sh
git add -A img
git commit -qm "Photos : $S"
git push "https://x-access-token:$(gh auth token)@github.com/ilboudoregis1-maker/cns-store.git" main
echo "PHOTOS EN LIGNE"
