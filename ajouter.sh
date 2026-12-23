#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
[ -n "$1" ] || { echo 'Usage : bash ajouter.sh "Nom" "Description" "lien"'; exit 1; }
case "$1$2$3" in *'"'*|*\\*) echo "Pas de guillemets ni de barre oblique inverse"; exit 1;; esac
N="{\"nom\":\"$1\",\"description\":\"$2\",\"lien\":\"$3\"}"
{ grep '^{' apps.json | grep -vF "{\"nom\":\"$1\"," | sed 's/,$//'; printf '%s\n' "$N"; } |
  awk 'BEGIN{print "["} NR>1{print p ","} {p=$0} END{print p; print "]"}' > apps.tmp
mv apps.tmp apps.json
git add apps.json && git commit -qm "Application : $1" && git push "https://x-access-token:$(gh auth token)@github.com/ilboudoregis1-maker/cns-store.git" main
