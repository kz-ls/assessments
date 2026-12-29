# Response comparison

Compares the original HackerRank API responses with the response from our endpoint, `GET /api/author-history`.
Captured on 2026-12-29 by running the commands shown.

To reproduce, start the app with `./gradlew bootRun`. The commands need [`jq`](https://jqlang.org), which trims the
original responses to the fields the endpoint uses. Remove the `jq` part to see the full response.

| Author | Case | Expected |
|---|---|---|
| `saintamh` | `about` is empty | `about` is skipped, so only the titles are returned. |
| `panny` | `about` is empty | `about` is skipped. |
| `guelo` | `about` is empty | `about` is skipped. |
| `pkiller` | `about` is empty, several articles | `about` is skipped and all titles are returned in order. |
| `patricktomas` | `title` is null | `story_title` is used instead. |
| `WisNorCan` | `title` is null, and one record has neither title | The first record uses `story_title`. The second has no usable title and is ignored. |
| `coloneltcb` | two pages of articles, one null `title` | Both pages are fetched, and `story_title` is used for the null `title`. |

## saintamh: `about` is empty

`about` is skipped, so only the titles are returned.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=saintamh' | jq '.data[] | {username, about}'
```

```json
{
  "username": "saintamh",
  "about": ""
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=saintamh&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": "Google Is Eating Our Mail",
      "story_title": null
    },
    {
      "title": "Why I’m Suing the US Government",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=saintamh' | jq
```

```json
[
  "Google Is Eating Our Mail",
  "Why I’m Suing the US Government"
]
```

## panny: `about` is empty

`about` is skipped.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=panny' | jq '.data[] | {username, about}'
```

```json
{
  "username": "panny",
  "about": ""
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=panny&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": "F.C.C. Repeals Net Neutrality Rules",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=panny' | jq
```

```json
[
  "F.C.C. Repeals Net Neutrality Rules"
]
```

## guelo: `about` is empty

`about` is skipped.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=guelo' | jq '.data[] | {username, about}'
```

```json
{
  "username": "guelo",
  "about": ""
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=guelo&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": "W3C abandons consensus, standardizes DRM, EFF resigns",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=guelo' | jq
```

```json
[
  "W3C abandons consensus, standardizes DRM, EFF resigns"
]
```

## pkiller: `about` is empty, several articles

`about` is skipped and all titles are returned in order.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=pkiller' | jq '.data[] | {username, about}'
```

```json
{
  "username": "pkiller",
  "about": ""
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=pkiller&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": "Show HN: A retro video game console I've been working on in my free time",
      "story_title": null
    },
    {
      "title": "Don't Fly During Ramadan",
      "story_title": null
    },
    {
      "title": "Pardon Snowden",
      "story_title": null
    },
    {
      "title": "Chrome 69 will keep Google Cookies when you tell it to delete all cookies",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=pkiller' | jq
```

```json
[
  "Show HN: A retro video game console I've been working on in my free time",
  "Don't Fly During Ramadan",
  "Pardon Snowden",
  "Chrome 69 will keep Google Cookies when you tell it to delete all cookies"
]
```

## patricktomas: `title` is null

`story_title` is used instead.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=patricktomas' | jq '.data[] | {username, about}'
```

```json
{
  "username": "patricktomas",
  "about": "[ my public key: https://keybase.io/ptrcktms; my proof: https://keybase.io/ptrcktms/sigs/Z_woLEAc6ZrVtIAdZbAyp23r7vsL_clxNE3RE8DEmGQ ]"
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=patricktomas&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": null,
      "story_title": "Steve Jobs has passed away."
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=patricktomas' | jq
```

```json
[
  "[ my public key: https://keybase.io/ptrcktms; my proof: https://keybase.io/ptrcktms/sigs/Z_woLEAc6ZrVtIAdZbAyp23r7vsL_clxNE3RE8DEmGQ ]",
  "Steve Jobs has passed away."
]
```

## WisNorCan: `title` is null, and one record has neither title

The first record uses `story_title`. The second has no usable title and is ignored.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=WisNorCan' | jq '.data[] | {username, about}'
```

```json
{
  "username": "WisNorCan",
  "about": "bayesian optimist"
}
```

### Original: articles

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=WisNorCan&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 1,
  "data": [
    {
      "title": null,
      "story_title": "Switch from Chrome to Firefox"
    },
    {
      "title": "",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=WisNorCan' | jq
```

```json
[
  "bayesian optimist",
  "Switch from Chrome to Firefox"
]
```

## coloneltcb: two pages of articles, one null `title`

Both pages are fetched, and `story_title` is used for the null `title`.

### Original: article_users

```bash
curl -s 'https://jsonmock.hackerrank.com/api/article_users?username=coloneltcb' | jq '.data[] | {username, about}'
```

```json
{
  "username": "coloneltcb",
  "about": "I work at Twilio, with Jol Franusic. Comments are my own.<p>[ my public key: https://keybase.io/selviano; my proof: https://keybase.io/selviano/sigs/fxZxeSakx-aPR2d0iICZU9FpHnDqPDW0Kz4s9OkrGS0 ]"
}
```

### Original: articles (page 1)

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=coloneltcb&page=1' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 1,
  "total_pages": 2,
  "data": [
    {
      "title": "Paul Allen has died",
      "story_title": null
    },
    {
      "title": "No Thank You, Mr. Pecker",
      "story_title": null
    },
    {
      "title": "Uber Paid Hackers to Delete Stolen Data on 57M People",
      "story_title": null
    },
    {
      "title": "Facebook Network Breach Impacts Up to 50M Users",
      "story_title": null
    },
    {
      "title": "Leonard Nimoy, Spock of ‘Star Trek,’ Dies at 83",
      "story_title": null
    },
    {
      "title": "Obama Commutes Bulk of Chelsea Manning’s Sentence",
      "story_title": null
    },
    {
      "title": "Apple has pushed a silent Mac update to remove hidden Zoom web server",
      "story_title": null
    },
    {
      "title": "Uber's playbook for sabotaging Lyft",
      "story_title": null
    },
    {
      "title": "Silicon Valley Women, in Cultural Shift, Frankly Describe Sexual Harassment",
      "story_title": null
    },
    {
      "title": "AMP for email is a terrible idea",
      "story_title": null
    }
  ]
}
```

### Original: articles (page 2)

```bash
curl -s 'https://jsonmock.hackerrank.com/api/articles?author=coloneltcb&page=2' | jq '{page, total_pages, data: [.data[] | {title, story_title}]}'
```

```json
{
  "page": 2,
  "total_pages": 2,
  "data": [
    {
      "title": null,
      "story_title": "How Uber Used Secret “Greyball” Tool to Deceive Authorities Worldwide"
    },
    {
      "title": "FTC Probing Facebook for Use of Personal Data, Source Says",
      "story_title": null
    },
    {
      "title": "WhatsApp co-founder tells everyone to delete Facebook",
      "story_title": null
    },
    {
      "title": "Hijack of Amazon’s domain service used to reroute web traffic for two hours",
      "story_title": null
    }
  ]
}
```

### Ours

```bash
curl -s 'http://localhost:8080/api/author-history?author=coloneltcb' | jq
```

```json
[
  "I work at Twilio, with Jol Franusic. Comments are my own.<p>[ my public key: https://keybase.io/selviano; my proof: https://keybase.io/selviano/sigs/fxZxeSakx-aPR2d0iICZU9FpHnDqPDW0Kz4s9OkrGS0 ]",
  "Paul Allen has died",
  "No Thank You, Mr. Pecker",
  "Uber Paid Hackers to Delete Stolen Data on 57M People",
  "Facebook Network Breach Impacts Up to 50M Users",
  "Leonard Nimoy, Spock of ‘Star Trek,’ Dies at 83",
  "Obama Commutes Bulk of Chelsea Manning’s Sentence",
  "Apple has pushed a silent Mac update to remove hidden Zoom web server",
  "Uber's playbook for sabotaging Lyft",
  "Silicon Valley Women, in Cultural Shift, Frankly Describe Sexual Harassment",
  "AMP for email is a terrible idea",
  "How Uber Used Secret “Greyball” Tool to Deceive Authorities Worldwide",
  "FTC Probing Facebook for Use of Personal Data, Source Says",
  "WhatsApp co-founder tells everyone to delete Facebook",
  "Hijack of Amazon’s domain service used to reroute web traffic for two hours"
]
```
