#!/bin/sh
set -eu

if [ "$#" -lt 1 ]; then
  echo "usage: verify.sh <golden-or-test-dir>" >&2
  exit 2
fi

target_dir="$1"
if [ ! -e "$target_dir" ]; then
  echo "error: path does not exist: $target_dir" >&2
  exit 2
fi

found=0

for file in $(find "$target_dir" -type f | LC_ALL=C sort); do
  case "$file" in
    *.received|*.received.json|*.received.txt|*.received.*)
      echo "$file:1: SK015-R06 Unapproved .received file present"
      found=1
      continue
      ;;
  esac

  case "$file" in
    *.approved.json|*.approved.txt|*.approved|*.golden|*.golden.json)
      if [ ! -s "$file" ]; then
        echo "$file:1: SK015-R03 Golden file is empty (0 bytes)"
        found=1
        continue
      fi

      non_blank=$(grep -c '[^[:space:]]' "$file" || true)
      if [ "$non_blank" -eq 0 ]; then
        echo "$file:1: SK015-R03 Golden file contains only whitespace"
        found=1
        continue
      fi

      awk '
        /[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}/ {
          print FILENAME ":" FNR ": SK015-R02 Golden contains nondeterministic ISO-8601 timestamp"
        }
        /[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}/ {
          print FILENAME ":" FNR ": SK015-R02 Golden contains nondeterministic UUID"
        }
        /[a-z_][a-z0-9_]*\.[A-Za-z0-9_.$]+@[0-9a-fA-F]{5,8}/ {
          print FILENAME ":" FNR ": SK015-R02 Golden contains default Object.hashCode"
        }
      ' "$file" > "${file}.chartest.tmp" || true

      if [ -s "${file}.chartest.tmp" ]; then
        cat "${file}.chartest.tmp"
        found=1
      fi
      rm -f "${file}.chartest.tmp"
      ;;
  esac
done

if [ "$found" -ne 0 ]; then
  exit 1
fi
exit 0
