// Tales of Memory: subscribers and latest comments from youtube.json (a GitHub Action writes it each hour), the clips with their views from the RSS of the playlist Forgotten Chapters.
// One view at a time over the clip's thumbnail: the subscribers, then each clip from the newest, in turn every 15 minutes or by the arrow.
const DATA = "https://raw.githubusercontent.com/Joalien/tom-yt-stats/main/youtube.json";
const CLIPS = "https://www.youtube.com/feeds/videos.xml?playlist_id=PLi0uC9orNv2VaPjZgs0uIbibeL-G6uYvx";
const FEED = "https://www.youtube.com/feeds/videos.xml?channel_id=UC1bliKVFQA3UtoPsMo4zwxg";   // its Shorts
const CHANNEL = "https://www.youtube.com/channel/UC1bliKVFQA3UtoPsMo4zwxg";
const WATCH = "https://www.youtube.com/watch?v=";
const THUMB = id => "https://i.ytimg.com/vi/" + id + "/mqdefault.jpg";   // 16:9, with no black bands
const SHORT = id => "https://i.ytimg.com/vi/" + id + "/oar2.jpg";   // a Short's picture, upright (1080x1920)
const LOGO = "https://yt3.googleusercontent.com/xY8GELjiUKBYfSb7RpNG2e4lNR_BHr74QeST9GXEhGhyMqDafFLnlAhmsHir-yso58FQrSchttQ=s400-c-k-c0x00ffffff-no-rj";   // the channel's picture: the band's gold logo on black
const STEP = 15 * 60000;
const M = Modifier, { Normal, SemiBold, Bold } = FontWeight, mid = Alignment.CenterVertically;
// white words on a dark veil over the thumbnail, the views on the band's yellow
const K = { ground: Color("#2F2601"), black: Color.Black, ink: Color.White, soft: Color(0xD9FFFFFF), veil: Brush.verticalGradient([Color(0x80000000), Color(0xD9000000)]), accent: Color("#F3D350"), onAccent: Color("#261F01") };
// SYSTEM. E = edge(ctx).
const edge = ctx => (ctx.width < 150 || ctx.height < 130 ? 16 : 20);
const say = (text, size, weight, color, m = M, more) => Text(String(text), m, { fontSize: size, fontWeight: weight, color, letterSpacing: 0, maxLines: 1, overflow: TextOverflow.Ellipsis, ...(more?.maxLines > 1 && size < 20 ? { lineHeight: size * 1.3 } : {}), ...more });
const tag = (text, size) => Box(M.heightIn({ min: size > 13 ? 36 : 30 }).background(K.accent, RoundedCornerShape(10)).padding({ horizontal: 10 }), { contentAlignment: Alignment.Center }, say(text, size, Bold, K.onAccent));
const heroSize = (value, room, most = 34) => [48, 34, 28].find(s => s <= most && [...String(value)].reduce((w, c) => w + (/[a-z .,:]/.test(c) ? 0.52 : c > '⹿' ? 1 : 0.6), 0) * s <= room * 0.92) ?? 20;
// DATES.
const DAY = 86400000;
const dayAt = (year, month, day) => Date.UTC(year, month - 1, day) / DAY;
const FORMATS = new Map(), formatOf = (locale, options) => { const key = locale + JSON.stringify(options); if (!FORMATS.has(key)) FORMATS.set(key, new Intl.DateTimeFormat(locale, options)); return FORMATS.get(key); };
const dayOf = (when, zone) => {
  if (typeof when === "string" && /^\d{4}-\d{2}-\d{2}([T ][\d:.]+)?$/.test(when)) return dayAt(+when.slice(0, 4), +when.slice(5, 7), +when.slice(8, 10));
  if (typeof when === "number" && Math.abs(when) < 1e7) return when;
  const date = new Date(typeof when === "number" && when >= 1e9 && when < 4e9 ? when * 1000 : when ?? NaN), p = {};
  if (isNaN(date)) return NaN;
  for (const { type, value } of formatOf("en-US", { timeZone: zone, year: "numeric", month: "numeric", day: "numeric" }).formatToParts(date)) p[type] = +value;
  return dayAt(p.year, p.month, p.day);
};
const sayDay = (day, locale, options = { weekday: "short", month: "short", day: "numeric" }) => formatOf(locale, { ...options, timeZone: "UTC" }).format(new Date(day * DAY));
// RSS.
const ENTITIES = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'" };
const unxml = s => s.replace(/&(#x[0-9a-f]+|#\d+|[a-z]+);/gi, (m, e) => e[0] !== "#" ? ENTITIES[e.toLowerCase()] ?? m : String.fromCodePoint(e[1].toLowerCase() === "x" ? parseInt(e.slice(2), 16) : +e.slice(1)));
const pick = (xml, re) => (re.exec(xml) || [])[1];
const flat = s => String(s ?? "").replace(/\s+/g, " ").trim();
// NAMES. A clip's name without the band's name and the "(Official … Video)", which every clip has;
// the song, which a clip and its Short share ("Candlelight — Tales of Memory · Forgotten Chapters").
const short = t => t.replace(/\s*[–—·-]\s*Tales of Memory\b|\bTales of Memory\s*[–—·-]\s*/gi, " ").replace(/\s*\(official[^)]*\)/gi, "").replace(/\s+/g, " ").trim() || t;
const song = t => short(t).replace(/\s*·.*$/, "").replace(/\s*\([^)]*\)/g, "").trim().toLowerCase();

widget = {
  initialState: { subs: null, comments: [], clips: [], turn: 0, shorts: {} }, refreshMinutes: 60,
  async load(ctx) {
    const [a, b, f] = await Promise.all([fetch(DATA), fetch(CLIPS), fetch(FEED)]);
    if (!a.ok || !b.ok) throw new Error("HTTP " + (a.ok ? b.status : a.status));
    const data = await a.json(), xml = await b.text(), feed = f.ok ? await f.text() : "";
    if (typeof data?.subscribers !== "number") throw new Error("no subscribers");
    ctx.state.subs = data.subscribers;
    ctx.state.comments = (Array.isArray(data.comments) ? data.comments : []).filter(c => typeof c?.url === "string" && c.url.startsWith(WATCH)).slice(0, 20)
      .map(c => ({ id: c.url.split("lc=")[1] || c.url, vid: pick(c.url, /[?&]v=([\w-]+)/) ?? "", text: flat(c.text), day: String(c.day ?? ""), url: c.url }));
    // the playlist keeps its own order: the newest clip first here
    ctx.state.clips = [...xml.matchAll(/<entry>([\s\S]*?)<\/entry>/g)].map(([, e]) => {
      const views = pick(e, /<media:statistics views="(\d+)"/);
      return { id: pick(e, /<yt:videoId>([\w-]+)</), title: flat(unxml(pick(e, /<title>([^<]*)</) ?? "")), published: pick(e, /<published>([^<]+)</) ?? "", views: views == null ? null : +views };
    }).filter(c => c.id).sort((x, y) => y.published.localeCompare(x.published)).slice(0, 20);
    // each song's Short, by its name; the feed holds only the last 15 videos, so the ones found before stay, and a live one gives way to the other
    const shorts = { ...(ctx.state.shorts ?? {}) };
    for (const [, e] of feed.matchAll(/<entry>([\s\S]*?)<\/entry>/g)) {
      const id = pick(e, /<yt:videoId>([\w-]+)</), title = flat(unxml(pick(e, /<title>([^<]*)</) ?? "")), live = /\(live\)/i.test(title);
      if (id && e.includes("/shorts/") && (!shorts[song(title)] || (shorts[song(title)].live && !live))) shorts[song(title)] = { id, live };
    }
    ctx.state.shorts = shorts;
  },
  actions: { async next(ctx) { ctx.state.turn = ((ctx.state.turn ?? 0) + 1) % 1000; } },
  // a new view each quarter of an hour
  timeline(ctx) { const k = Math.floor(ctx.now / STEP); return Array.from({ length: 48 }, (_, i) => ({ at: (k + i + 1) * STEP, state: {} })); },
  render(ctx) {
    const W = ctx.width, H = ctx.height, E = edge(ctx), s = ctx.state, low = H < 160, wide = W >= 250, roomy = H >= 280;
    const num = v => new Intl.NumberFormat(ctx.locale).format(v);
    const day = when => { const d = dayOf(when, ctx.timeZone); return isNaN(d) ? "" : sayDay(d, "fr-FR", { day: "numeric", month: "short" }); };
    const clips = s.clips ?? [], n = 1 + clips.length, at = ((Math.floor(ctx.now / STEP) + (s.turn ?? 0)) % n + n) % n, clip = at ? clips[at - 1] : null;
    // where this view stands and the arrow to the next one: on the right, else in a bar at the foot of a narrow cell
    const right = wide || low || (H < 200 && W >= 200), innerW = W - 2 * E, mw = right ? innerW - 52 : innerW;
    const next = n > 1 ? IconButton(M.size(40), { onClick: action("next") }, Icon("arrowRight", M.size(20), { tint: K.ink, contentDescription: "Vue suivante" })) : null;
    const where = n > 1 ? say(at + 1 + "/" + n, 13, Normal, K.soft) : null;
    let main;
    // tall and large: the views of every clip as bars, this one lit
    const top = Math.max(1, ...clips.map(c => c.views ?? 0)), k = clips.length;
    const chart = roomy && k > 1 ? Canvas(M.fillMaxWidth().height(Math.round(H * 0.18)).semantics({ contentDescription: "Vues des " + k + " clips" }), { viewport: [k * 10, 100] }, d => {
      clips.forEach((c, i) => { const h = Math.max(4, 100 * (c.views ?? 0) / top), x = (k - 1 - i) * 10; d.drawRoundRect({ color: c === clip ? K.accent : K.soft.copy({ alpha: 0.45 }), topLeft: Offset(x + 2, 100 - h), size: Size(6, h), cornerRadius: CornerRadius(2) }); });
    }) : null;
    if (!clip) {
      const heroText = s.subs == null ? (ctx.loadError ? "Pas de données" : "Un instant") : num(s.subs);
      const total = clips.reduce((t, c) => t + (c.views ?? 0), 0), last = clips[0];  // the name of the clip is its thumbnail
      const more = low ? [] : [say("Tales of Memory", 13, Normal, K.soft)];
      main = Column(M.fillMaxWidth(), { verticalArrangement: Arrangement.spacedBy(8) }, chart, Column(M.fillMaxWidth().heightIn({ min: 32 }).clickable(openUrl(CHANNEL)), { verticalArrangement: Arrangement.spacedBy(4) },
        say("Abonnés", 15, Normal, K.soft),
        say(heroText, s.subs == null ? 20 : heroSize(heroText, mw, roomy ? 48 : 34), Bold, K.ink, M, { fontFeatureSettings: "tnum", maxLines: 2 }), ...more));
    } else {
      // the clip, which its thumbnail names: its views, then all its latest comments in a list (beside them in a low cell)
      const size = roomy && W >= 300 ? 15 : 13;
      const views = tag(clip.views == null ? day(clip.published) : num(clip.views) + (clip.views < 2 ? " vue" : " vues"), size);
      const head = Box(M.heightIn({ min: 36 }).clickable(openUrl(WATCH + clip.id)), { contentAlignment: Alignment.CenterStart }, views);
      const mine = (s.comments ?? []).filter(c => c.vid === clip.id);
      const comment = c => Column(M.fillMaxWidth().heightIn({ min: 32 }).clickable(openUrl(c.url)).padding({ vertical: 4 }), { verticalArrangement: Arrangement.spacedBy(4) },
        say("« " + c.text + " »", size, Normal, K.ink, M, { maxLines: 12 }), low ? null : say(day(c.day), 13, Normal, K.soft));
      const list = mine.length ? LazyColumn(M.weight(1).fillMaxWidth(), items(mine, { key: c => c.id }, comment))
        : Box(M.weight(1).fillMaxWidth(), say("Aucun commentaire", size, Normal, K.soft, M, { maxLines: 3 }));
      main = low ? Row(M.fillMaxSize(), { horizontalArrangement: Arrangement.spacedBy(12) }, head, list)
        : Column(M.fillMaxSize(), { verticalArrangement: Arrangement.spacedBy(8) }, chart, head, list);
    }
    const body = right
      ? Row(M.fillMaxSize().padding({ horizontal: E, vertical: low ? 12 : E }), { horizontalArrangement: Arrangement.spacedBy(12) },
        Column(M.weight(1).fillMaxHeight(), { verticalArrangement: low && !clip ? Arrangement.Center : Arrangement.Top }, main),
        Column(M.width(40).fillMaxHeight(), { horizontalAlignment: Alignment.CenterHorizontally, verticalArrangement: Arrangement.SpaceBetween }, where, next))
      : Column(M.fillMaxSize().padding({ horizontal: E, top: E, bottom: E - 4 }),
        Column(M.weight(1).fillMaxWidth(), main),
        Row(M.fillMaxWidth().heightIn({ min: 40 }), { verticalAlignment: mid, horizontalArrangement: Arrangement.spacedBy(8) }, Box(M.weight(1), where), next));
    // behind a clip its thumbnail (in an upright cell its Short's, if it has one), behind the subscribers the whole logo on the black that it has
    const upright = clip && H >= 1.5 * W ? s.shorts?.[song(clip.title)] : null;
    const frame = Box(M.fillMaxSize().background(clip ? K.ground : K.black),
      clip ? Image(upright ? SHORT(upright.id) : THUMB(clip.id), M.fillMaxSize(), { contentScale: ContentScale.Crop, contentDescription: "Miniature de " + short(clip.title) })
        : Image(LOGO, M.fillMaxSize(), { contentScale: ContentScale.Fit, contentDescription: "Logo de Tales of Memory" }),
      Box(M.fillMaxSize().background(K.veil)), body);
    return MaterialTheme({ colorScheme: { primary: K.accent, onPrimary: K.onAccent } }, Surface({ color: K.ground, contentColor: K.ink }, frame));
  },
};
