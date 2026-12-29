#!/usr/bin/env bash
#
# Checks the running app against each requirement in the brief, using live HackerRank data.
#
# Usage: start the app with ./gradlew bootRun, then run ./scripts/acceptance-test.sh
# Set BASE_URL to test another address. Exits with 1 if any check fails.

set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
ENDPOINT="$BASE_URL/api/author-history"
UPSTREAM="https://jsonmock.hackerrank.com/api"

passed=0
failed=0
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

section() { printf '\n%s\n' "$1"; }

# check <description> <expected> <actual>
check() {
	if [ "$2" = "$3" ]; then
		passed=$((passed + 1))
		printf '  PASS  %s\n' "$1"
	else
		failed=$((failed + 1))
		printf '  FAIL  %s\n        expected: %s\n        actual:   %s\n' "$1" "$2" "$3"
	fi
}

die() {
	echo "$1" >&2
	exit 1
}

history() { curl -s -m 60 -G --data-urlencode "author=$1" "$ENDPOINT" | jq -c . 2>/dev/null; }
status() { curl -s -m 60 -o /dev/null -w '%{http_code}' "$1"; }

# Downloads every page of an upstream resource into one JSON array.
download() {
	local pages page
	curl -sf -m 30 "$UPSTREAM/$1?page=1" >"$tmp/$1.1" || return 1
	pages="$(jq .total_pages "$tmp/$1.1")" || return 1
	for ((page = 1; page <= pages; page++)); do
		[ "$page" -eq 1 ] || curl -sf -m 30 "$UPSTREAM/$1?page=$page" >"$tmp/$1.$page" || return 1
		jq -c '.data[]' "$tmp/$1.$page" || return 1
	done | jq -s . >"$tmp/$1.json"
}

# Works out an author's history from the raw data, independently of the app.
expected_history() {
	jq -cn --arg author "$1" --slurpfile users "$tmp/article_users.json" --slurpfile articles "$tmp/articles.json" '
		def present: . != null and . != "";
		[
			($users[0][] | select(.username == $author) | .about),
			($articles[0][] | select(.author == $author) | if (.title | present) then .title else .story_title end)
		] | map(select(present))'
}

for tool in curl jq; do
	command -v "$tool" >/dev/null || die "This script needs $tool."
done
curl -s -m 5 -o /dev/null "$BASE_URL" || die "No app is running at $BASE_URL. Start it with ./gradlew bootRun"

echo "Testing $ENDPOINT"

section "Steps 1 and 7: return the history as an array of strings"
check "responds with 200" "200" "$(status "$ENDPOINT?author=epaga")"
check "every item is a string" "true" \
	"$(history epaga | jq 'type == "array" and length > 0 and all(.[]; type == "string")')"

section "Steps 2 and 3: about comes first, and is skipped when empty"
check "about is the first item (WisNorCan)" "bayesian optimist" "$(history WisNorCan | jq -r '.[0]')"
check "empty about is skipped (saintamh)" \
	'["Google Is Eating Our Mail","Why I’m Suing the US Government"]' "$(history saintamh)"

section "Steps 4 and 5: article titles"
check "title is used (panny)" '["F.C.C. Repeals Net Neutrality Rules"]' "$(history panny)"
check "story_title is used when title is null (patricktomas)" \
	"Steve Jobs has passed away." "$(history patricktomas | jq -r '.[1]')"
check "article with neither title is ignored (WisNorCan)" \
	'["bayesian optimist","Switch from Chrome to Firefox"]' "$(history WisNorCan)"

section "Step 6: every page is fetched"
coloneltcb="$(history coloneltcb)"
check "about and all 14 articles from 2 pages (coloneltcb)" "15" "$(jq length <<<"$coloneltcb")"
check "last article of page 2 comes last" \
	"Hijack of Amazon’s domain service used to reroute web traffic for two hours" "$(jq -r '.[-1]' <<<"$coloneltcb")"

section "Our own decisions (see README)"
check "unknown author returns 200" "200" "$(status "$ENDPOINT?author=nosuchuser123")"
check "unknown author returns an empty array" "[]" "$(history nosuchuser123)"
check "blank author returns 400" "400" "$(status "$ENDPOINT?author=")"
check "missing author returns 400" "400" "$(status "$ENDPOINT")"

section "Every author: response matches the raw HackerRank data"
download article_users && download articles || die "Could not download the HackerRank data."
authors="$(jq -rn --slurpfile users "$tmp/article_users.json" --slurpfile articles "$tmp/articles.json" \
	'[$users[0][].username, $articles[0][].author] | unique[]')"
[ -n "$authors" ] || die "The HackerRank data has no authors."

# Usernames only contain letters, digits, _ and -, so they are safe as file names.
export -f history
export ENDPOINT tmp
printf '%s\n' "$authors" | xargs -P 4 -I {} bash -c 'history "$1" >"$tmp/history.$1"' _ {}
for author in $authors; do
	check "$author" "$(expected_history "$author")" "$(cat "$tmp/history.$author")"
done

printf '\n%d passed, %d failed\n' "$passed" "$failed"
if [ "$failed" -eq 0 ]; then
	echo "RESULT: PASS"
else
	echo "RESULT: FAIL"
	exit 1
fi
