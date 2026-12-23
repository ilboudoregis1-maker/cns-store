for f in img/*.jpg; do
  [ -f "$f" ] || continue
  case "$f" in *-icon.jpg) t='256x256>';; *) t='720x1600>';; esac
  magick "$f" -resize "$t" -background white -flatten -strip -quality 78 "jpg:$f"
done
