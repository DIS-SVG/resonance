(() => {
  "use strict";

  const DEMO_TRACKS = [
    {
      id: "demo_amber_drift",
      title: "Amber Drift",
      artist: "Resonance Studio",
      album: "Open Waves Vol. I",
      genre: "Ambient",
      duration: 20,
      src: "assets/amber_drift.wav",
      art: "assets/cover_amber_drift.jpg",
      isDemo: true,
      dateAdded: 300
    },
    {
      id: "demo_midnight_cassette",
      title: "Midnight Cassette",
      artist: "Resonance Studio",
      album: "Open Waves Vol. I",
      genre: "Lo-Fi",
      duration: 19,
      src: "assets/midnight_cassette.wav",
      art: "assets/cover_midnight_cassette.jpg",
      isDemo: true,
      dateAdded: 200
    },
    {
      id: "demo_pine_echo",
      title: "Pine Echo",
      artist: "Resonance Studio",
      album: "Open Waves Vol. I",
      genre: "Acoustic",
      duration: 20,
      src: "assets/pine_echo.wav",
      art: "assets/cover_pine_echo.jpg",
      isDemo: true,
      dateAdded: 100
    }
  ];

  const EQ_FREQS = [60, 230, 910, 3600, 14000];
  const EQ_PRESETS = [
    { id: "flat", name: "Flat", bands: [0, 0, 0, 0, 0], bass: 0 },
    { id: "warm", name: "Warm Analog", bands: [0.32, 0.2, 0.05, -0.08, -0.15], bass: 0.28 },
    { id: "bass", name: "Bass Boost", bands: [0.68, 0.42, 0, 0.08, 0.14], bass: 0.65 },
    { id: "vocal", name: "Vocal", bands: [-0.18, 0.08, 0.44, 0.36, 0.1], bass: 0.05 },
    { id: "acoustic", name: "Acoustic", bands: [0.24, 0.16, 0.1, 0.26, 0.32], bass: 0.18 },
    { id: "night", name: "Late Night", bands: [0.38, 0.1, -0.16, -0.1, 0.06], bass: 0.35 }
  ];

  const SORT_ORDERS = [
    { id: "title", label: "Title" },
    { id: "artist", label: "Artist" },
    { id: "album", label: "Album" },
    { id: "duration", label: "Duration" },
    { id: "recent", label: "Recent" }
  ];

  const VIZ_STYLES = [
    { id: "bars", label: "Spectrum" },
    { id: "wave", label: "Waveform" },
    { id: "radial", label: "Vinyl Pulse" }
  ];

  const DISCOVER_SOURCES = {
    all: {
      label: "All Sources",
      subtitle: "SEARCH AUDIUS, ARCHIVE, RADIO & ITUNES AT ONCE",
      placeholder: "SEARCH ANY SONG, ARTIST, OR STATION…",
      notice: "Searches free full tracks (Audius), Archive.org, Live Radio, Jamendo (if key set), and iTunes 30s previews (+ legal Full ↗ links to Spotify / YouTube Music / JioSaavn).",
      chips: ["Trending", "Bollywood", "A.R. Rahman", "Tamil", "Lo-Fi", "Arijit Singh", "Jazz", "Electronic"]
    },
    audius: {
      label: "Full Tracks",
      subtitle: "FREE FULL-LENGTH SONGS VIA AUDIUS",
      placeholder: "SEARCH FREE FULL-LENGTH SONGS…",
      notice: "Streams full-length songs freely from independent creators via Audius. No account or API key required.",
      chips: ["All", "Electronic", "Hip-Hop/Rap", "Pop", "Ambient", "Rock", "R&B/Soul", "Lo-Fi"]
    },
    archive: {
      label: "Archive.org",
      subtitle: "PUBLIC-DOMAIN AUDIO & LIVE CONCERTS",
      placeholder: "SEARCH ARCHIVE.ORG (JAZZ, LIVE, FOLK)…",
      notice: "Public-domain recordings and live concerts from Internet Archive. Tapping an item resolves its first playable MP3.",
      chips: ["jazz", "classical", "ambient", "blues", "folk", "live concert", "synth"]
    },
    radio: {
      label: "Live Radio",
      subtitle: "WORLDWIDE LIVE STATIONS · RADIO BROWSER",
      placeholder: "SEARCH STATIONS, GENRES, COUNTRIES…",
      notice: "Streams free live broadcasts worldwide via Radio Browser. No key required.",
      chips: ["Top", "Bollywood", "Pop", "Jazz", "Lo-Fi", "Rock", "Classical", "News"]
    },
    jamendo: {
      label: "Jamendo CC",
      subtitle: "CREATIVE COMMONS FULL TRACKS",
      placeholder: "SEARCH CREATIVE COMMONS TRACKS…",
      notice: "Jamendo streams full-length Creative Commons tracks using your own free client_id from devportal.jamendo.com.",
      chips: ["Popular", "lofi", "ambient", "rock", "electronic", "jazz", "acoustic"]
    },
    itunes: {
      label: "30s Previews",
      subtitle: "COMMERCIAL CATALOG PREVIEWS · ITUNES",
      placeholder: "SEARCH ARTISTS OR SONGS (30S PREVIEW)…",
      notice: "Commercial songs play official 30-second previews — full Spotify/Apple tracks require paid licensing.",
      chips: ["A.R. Rahman", "The Weeknd", "Daft Punk", "Taylor Swift", "Arijit Singh", "Coldplay"]
    },
    spotify: {
      label: "My Spotify",
      subtitle: "CONNECT YOUR OWN PLAYLISTS (OAUTH PKCE)",
      placeholder: "FILTER YOUR SPOTIFY PLAYLISTS…",
      notice: "Uses OAuth 2.0 Authorization Code + PKCE with your own Spotify Developer Client ID. Zero embedded secrets.",
      chips: ["My Playlists"]
    }
  };

  const SPEED_STEPS = [0.75, 1.0, 1.25, 1.5, 2.0];
  const STORAGE_KEY = "resonance_dossier_state_v2";

  const persisted = (() => {
    try { return JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}"); }
    catch { return {}; }
  })();

  const state = {
    localTracks: [],
    queue: [],
    currentIndex: 0,
    isPlaying: false,
    search: "",
    sortOrder: persisted.sortOrder || "title",
    theme: persisted.theme || "desk",
    vizStyle: persisted.vizStyle || "bars",
    showDemo: persisted.showDemo !== false,
    shuffle: !!persisted.shuffle,
    repeat: persisted.repeat || "all",
    speed: persisted.speed || 1.0,
    eqEnabled: persisted.eqEnabled !== false,
    eqPreset: persisted.eqPreset || "warm",
    eqBands: Array.isArray(persisted.eqBands) && persisted.eqBands.length === 5 ? persisted.eqBands : [...EQ_PRESETS[1].bands],
    bassBoost: typeof persisted.bassBoost === "number" ? persisted.bassBoost : 0.28,
    favorites: new Set(persisted.favorites || ["demo_amber_drift"]),
    recentIds: persisted.recentIds || [],
    playlists: Array.isArray(persisted.playlists) && persisted.playlists.length
      ? persisted.playlists
      : [{ id: "starter_late_night", name: "Late Night Sessions", trackIds: DEMO_TRACKS.map((t) => t.id) }],
    selectedPlaylistId: null,
    activeTab: "library",
    npView: "cover",
    sleepRemainingSec: 0,
    discoverSource: "all",
    discoverQuery: "",
    discoverGenre: "Trending",
    discoverResults: [],
    discoverLoading: false,
    discoverError: null,
    discoverLoadedOnce: false,
    savedOnlineTracks: persisted.savedOnlineTracks || {},
    jamendoClientId: persisted.jamendoClientId || "",
    spotifyClientId: persisted.spotifyClientId || "",
    spotifyToken: persisted.spotifyToken || "",
    spotifyPlaylists: []
  };

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        sortOrder: state.sortOrder,
        theme: state.theme,
        vizStyle: state.vizStyle,
        showDemo: state.showDemo,
        shuffle: state.shuffle,
        repeat: state.repeat,
        speed: state.speed,
        eqEnabled: state.eqEnabled,
        eqPreset: state.eqPreset,
        eqBands: state.eqBands,
        bassBoost: state.bassBoost,
        favorites: Array.from(state.favorites),
        recentIds: state.recentIds,
        playlists: state.playlists,
        savedOnlineTracks: state.savedOnlineTracks,
        jamendoClientId: state.jamendoClientId,
        spotifyClientId: state.spotifyClientId,
        spotifyToken: state.spotifyToken
      }));
    } catch { /* ignore */ }
  }

  // Handle Spotify OAuth 2.0 PKCE callback if returning with ?code=
  async function handleSpotifyCallbackIfPresent() {
    const params = new URLSearchParams(window.location.search);
    const code = params.get("code");
    const verifier = localStorage.getItem("resonance_spotify_verifier");
    const clientId = state.spotifyClientId;
    if (!code || !verifier || !clientId) return;
    try {
      const redirectUri = window.location.origin + window.location.pathname;
      const body = new URLSearchParams({
        client_id: clientId,
        grant_type: "authorization_code",
        code,
        redirect_uri: redirectUri,
        code_verifier: verifier
      });
      const res = await fetch("https://accounts.spotify.com/api/token", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body
      });
      if (res.ok) {
        const data = await res.json();
        if (data.access_token) {
          state.spotifyToken = data.access_token;
          saveState();
        }
      }
    } catch { /* leave unauthenticated */ }
    localStorage.removeItem("resonance_spotify_verifier");
    window.history.replaceState({}, document.title, window.location.pathname);
    state.discoverSource = "spotify";
    switchTab("discover");
  }

  async function startSpotifyPkceLogin(clientIdInput) {
    const clientId = (clientIdInput || state.spotifyClientId || "").trim();
    if (!clientId) return;
    state.spotifyClientId = clientId;
    saveState();

    const chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~";
    const arr = new Uint8Array(64);
    crypto.getRandomValues(arr);
    const verifier = Array.from(arr, (b) => chars[b % chars.length]).join("");
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
    const challenge = btoa(String.fromCharCode(...new Uint8Array(digest)))
      .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");

    localStorage.setItem("resonance_spotify_verifier", verifier);
    const redirectUri = window.location.origin + window.location.pathname;
    const authUrl = new URL("https://accounts.spotify.com/authorize");
    authUrl.searchParams.set("client_id", clientId);
    authUrl.searchParams.set("response_type", "code");
    authUrl.searchParams.set("redirect_uri", redirectUri);
    authUrl.searchParams.set("code_challenge_method", "S256");
    authUrl.searchParams.set("code_challenge", challenge);
    authUrl.searchParams.set("scope", "playlist-read-private playlist-read-collaborative user-library-read");
    window.location.href = authUrl.toString();
  }

  // Web Audio API pipeline (only attached for same-origin local/demo files so cross-origin streams never mute)
  const audio = new Audio();
  audio.preload = "auto";
  let audioCtx = null;
  let sourceNode = null;
  let eqNodes = [];
  let bassNode = null;
  let analyser = null;
  let fftData = new Uint8Array(64);
  let waveData = new Uint8Array(128);
  let sleepInterval = null;

  function ensureAudioGraph() {
    if (audioCtx) return;
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    audioCtx = new Ctx();
    sourceNode = audioCtx.createMediaElementSource(audio);
    eqNodes = EQ_FREQS.map((freq, idx) => {
      const f = audioCtx.createBiquadFilter();
      f.type = idx === 0 ? "lowshelf" : (idx === EQ_FREQS.length - 1 ? "highshelf" : "peaking");
      f.frequency.value = freq;
      f.Q.value = 1.1;
      return f;
    });
    bassNode = audioCtx.createBiquadFilter();
    bassNode.type = "lowshelf";
    bassNode.frequency.value = 95;
    analyser = audioCtx.createAnalyser();
    analyser.fftSize = 128;
    fftData = new Uint8Array(analyser.frequencyBinCount);
    waveData = new Uint8Array(analyser.fftSize);
    let prev = sourceNode;
    eqNodes.forEach((n) => { prev.connect(n); prev = n; });
    prev.connect(bassNode);
    bassNode.connect(analyser);
    analyser.connect(audioCtx.destination);
    applyEqToGraph();
  }

  function applyEqToGraph() {
    if (!eqNodes.length) return;
    eqNodes.forEach((n, i) => { n.gain.value = state.eqEnabled ? state.eqBands[i] * 12 : 0; });
    if (bassNode) bassNode.gain.value = state.eqEnabled ? state.bassBoost * 9 : 0;
  }

  const $ = (id) => document.getElementById(id);
  const fmtTime = (sec) => {
    const s = Math.max(0, Math.floor(sec || 0));
    return `${Math.floor(s / 60)}:${(s % 60).toString().padStart(2, "0")}`;
  };
  const fmtFreq = (hz) => (hz >= 1000 ? `${hz % 1000 === 0 ? hz / 1000 : (hz / 1000).toFixed(1)} kHz` : `${hz} Hz`);
  const fmtTrackCount = (n) => (n === 1 ? "1 TRACK" : `${n} TRACKS`);

  function allTracks() {
    return [...(state.showDemo ? DEMO_TRACKS : []), ...state.localTracks];
  }

  function allKnownTracks() {
    const base = allTracks();
    const seen = new Set(base.map((t) => t.id));
    const extras = [...Object.values(state.savedOnlineTracks), ...state.discoverResults].filter((t) => {
      if (seen.has(t.id)) return false;
      seen.add(t.id);
      return true;
    });
    return [...base, ...extras];
  }

  function rememberOnlineTrack(tr) {
    if (tr && tr.isOnline) {
      state.savedOnlineTracks[tr.id] = tr;
      saveState();
    }
  }

  function filteredTracks() {
    const q = state.search.trim().toLowerCase();
    let list = allTracks().filter((t) =>
      !q || t.title.toLowerCase().includes(q) || t.artist.toLowerCase().includes(q) ||
      t.album.toLowerCase().includes(q) || t.genre.toLowerCase().includes(q)
    );
    switch (state.sortOrder) {
      case "artist": list.sort((a, b) => a.artist.localeCompare(b.artist) || a.title.localeCompare(b.title)); break;
      case "album": list.sort((a, b) => a.album.localeCompare(b.album) || a.title.localeCompare(b.title)); break;
      case "duration": list.sort((a, b) => b.duration - a.duration); break;
      case "recent": list.sort((a, b) => b.dateAdded - a.dateAdded); break;
      default: list.sort((a, b) => a.title.localeCompare(b.title));
    }
    return list;
  }

  function currentTrack() {
    return state.queue[state.currentIndex] || allTracks()[0] || DEMO_TRACKS[0];
  }

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", state.theme);
  }

  async function resolveArchiveMp3(identifier) {
    const res = await fetch(`https://archive.org/metadata/${encodeURIComponent(identifier)}`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const json = await res.json();
    const mp3 = (json.files || []).find((f) => typeof f.name === "string" && f.name.toLowerCase().endsWith(".mp3"));
    if (!mp3) throw new Error("No playable MP3 file in this archive item.");
    return `https://archive.org/download/${identifier}/${mp3.name.split("/").map(encodeURIComponent).join("/")}`;
  }

  async function loadAndPlay(queue, index, autoPlay = true) {
    if (!queue.length) return;
    state.queue = queue;
    state.currentIndex = Math.max(0, Math.min(index, queue.length - 1));
    const tr = currentTrack();

    if (tr.src && tr.src.startsWith("archive://")) {
      const id = tr.src.replace("archive://", "");
      try {
        tr.src = await resolveArchiveMp3(id);
        rememberOnlineTrack(tr);
      } catch (err) {
        state.discoverError = err?.message || "Could not load Archive.org MP3.";
        renderDiscover();
        return;
      }
    }
    if (tr.externalUrl && !tr.src) {
      window.open(tr.externalUrl, "_blank", "noopener");
      return;
    }

    audio.src = tr.src;
    audio.playbackRate = state.speed;
    if (autoPlay) {
      if (!tr.isOnline) {
        ensureAudioGraph();
        if (audioCtx && audioCtx.state === "suspended") audioCtx.resume();
      }
      state.recentIds = [tr.id, ...state.recentIds.filter((id) => id !== tr.id)].slice(0, 8);
      saveState();
      audio.play().catch(() => {});
      state.isPlaying = true;
    }
    renderAll();
  }

  function togglePlayPause() {
    if (!currentTrack()?.isOnline) {
      ensureAudioGraph();
      if (audioCtx && audioCtx.state === "suspended") audioCtx.resume();
    }
    if (!audio.src) {
      loadAndPlay(filteredTracks(), 0, true);
      return;
    }
    if (audio.paused) {
      audio.play().catch(() => {});
      state.isPlaying = true;
    } else {
      audio.pause();
      state.isPlaying = false;
    }
    renderPlayerChrome();
  }

  function skipNext() {
    if (!state.queue.length) return;
    if (state.shuffle && state.queue.length > 1) {
      let next = state.currentIndex;
      while (next === state.currentIndex) next = Math.floor(Math.random() * state.queue.length);
      loadAndPlay(state.queue, next, true);
    } else {
      loadAndPlay(state.queue, (state.currentIndex + 1) % state.queue.length, true);
    }
  }

  function skipPrev() {
    if (!state.queue.length) return;
    if (audio.currentTime > 3) { audio.currentTime = 0; return; }
    loadAndPlay(state.queue, (state.currentIndex - 1 + state.queue.length) % state.queue.length, true);
  }

  audio.addEventListener("ended", () => {
    if (state.repeat === "one") { audio.currentTime = 0; audio.play().catch(() => {}); }
    else if (state.repeat === "all" || state.currentIndex < state.queue.length - 1) skipNext();
    else { state.isPlaying = false; renderPlayerChrome(); }
  });

  audio.addEventListener("loadedmetadata", () => {
    const tr = currentTrack();
    if (tr && Number.isFinite(audio.duration) && audio.duration > 0) {
      tr.duration = audio.duration;
      renderPlayerChrome();
    }
  });

  audio.addEventListener("timeupdate", () => {
    const tr = currentTrack();
    if (tr?.isLiveStream) {
      $("miniProgressBar").style.width = "100%";
      $("elapsedLabel").textContent = "LIVE";
      $("durationLabel").textContent = "RADIO";
      return;
    }
    const dur = audio.duration || tr?.duration || 1;
    const pct = Math.max(0, Math.min(1, audio.currentTime / dur));
    $("miniProgressBar").style.width = `${pct * 100}%`;
    if (!$("seekSlider").matches(":active")) $("seekSlider").value = Math.round(pct * 1000);
    $("elapsedLabel").textContent = fmtTime(audio.currentTime);
    $("durationLabel").textContent = fmtTime(dur);
    if (state.npView === "lyrics" && !$("nowPlayingModal").classList.contains("hidden")) {
      renderLyricsList();
    }
  });

  function toggleFav(id) {
    if (state.favorites.has(id)) state.favorites.delete(id);
    else state.favorites.add(id);
    saveState();
    renderAll();
  }

  function renderKpis() {
    $("kpiTracks").textContent = String(allTracks().length);
    $("kpiPlaylists").textContent = String(state.playlists.length);
    $("kpiFavs").textContent = String(state.favorites.size);
  }

  function renderTrackRow(tr, list, index, onRemove) {
    const isActive = currentTrack()?.id === tr.id;
    const row = document.createElement("div");
    row.className = `track-row${isActive ? " active" : ""}`;
    row.setAttribute("role", "listitem");
    const badgeText = tr.isDemo ? "DEMO" : (tr.sourceLabel || "");
    const badgeClass = tr.isLiveStream ? "demo-tag live" : "demo-tag";
    const metaTime = tr.isLiveStream ? "LIVE" : (tr.externalUrl && !tr.src ? "SPOTIFY" : fmtTime(tr.duration));
    row.innerHTML = `
      <div class="track-art-wrap">
        <img src="${tr.art || DEMO_TRACKS[0].art}" alt="${tr.title}" onerror="this.src='${DEMO_TRACKS[0].art}'" />
      </div>
      <div class="track-meta">
        <div class="track-title-line">
          <strong>${tr.title}</strong>
          ${badgeText ? `<span class="${badgeClass}">${badgeText}</span>` : ""}
        </div>
        <div class="track-sub">${tr.artist} · ${metaTime}</div>
      </div>
      <button class="icon-btn" data-act="fav" title="Favorite">${state.favorites.has(tr.id) ? "♥" : "♡"}</button>
      <button class="icon-btn" data-act="more" title="${onRemove ? "Remove" : "Add to playlist"}">${onRemove ? "✕" : "＋"}</button>
    `;
    row.addEventListener("click", (e) => {
      const btn = e.target.closest("button");
      if (btn) {
        e.stopPropagation();
        rememberOnlineTrack(tr);
        if (btn.dataset.act === "fav") toggleFav(tr.id);
        else if (btn.dataset.act === "more") {
          if (onRemove) onRemove(tr.id);
          else openAddToPlaylistDialog(tr);
        }
        return;
      }
      rememberOnlineTrack(tr);
      loadAndPlay(list, index, true);
    });
    return row;
  }

  function renderLibrary() {
    const list = filteredTracks();
    $("librarySubtitle").textContent = `${fmtTrackCount(allTracks().length)} · OPEN SOURCE & AD-FREE`;
    $("clearSearchBtn").classList.toggle("hidden", !state.search);

    const byId = new Map(allKnownTracks().map((t) => [t.id, t]));
    const recents = state.recentIds.map((id) => byId.get(id)).filter(Boolean);
    $("recentSection").classList.toggle("hidden", recents.length === 0 || !!state.search);
    const recentStrip = $("recentStrip");
    recentStrip.innerHTML = "";
    recents.forEach((tr) => {
      const card = document.createElement("div");
      card.className = "recent-card";
      card.innerHTML = `<img src="${tr.art || DEMO_TRACKS[0].art}" alt="${tr.title}" onerror="this.src='${DEMO_TRACKS[0].art}'" /><div class="recent-card-meta"><strong>${tr.title}</strong><span>${tr.artist}</span></div>`;
      card.addEventListener("click", () => {
        const idx = list.findIndex((x) => x.id === tr.id);
        loadAndPlay(idx >= 0 ? list : recents, Math.max(0, idx), true);
      });
      recentStrip.appendChild(card);
    });

    const sortRow = $("sortChips");
    sortRow.innerHTML = "";
    SORT_ORDERS.forEach((s) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.sortOrder === s.id ? " selected" : ""}`;
      b.textContent = s.label;
      b.addEventListener("click", () => { state.sortOrder = s.id; saveState(); renderLibrary(); });
      sortRow.appendChild(b);
    });

    const container = $("trackList");
    container.innerHTML = "";
    if (!list.length) {
      container.innerHTML = `<p class="mono-sub" style="text-align:center;padding:24px 0;">NO TRACKS MATCH YOUR FILTER.</p>`;
      return;
    }
    list.forEach((tr, idx) => container.appendChild(renderTrackRow(tr, list, idx, null)));
  }

  async function fetchDiscoverCatalog() {
    state.discoverLoading = true;
    state.discoverError = null;
    state.discoverLoadedOnce = true;
    renderDiscover();

    const src = state.discoverSource;
    const q = state.discoverQuery.trim();
    const genre = state.discoverGenre;

    try {
      let tracks = [];
      if (src === "all") {
        const eff = q || (genre === "Trending" || genre === "All" ? "" : genre);
        const enc = encodeURIComponent;
        const interleave = (lists) => {
          const maxLen = lists.reduce((m, l) => Math.max(m, l.length), 0);
          const out = [];
          for (let i = 0; i < maxLen; i++) {
            for (const l of lists) if (i < l.length) out.push(l[i]);
          }
          return out;
        };
        const jobs = [
          fetch(eff
            ? `https://api.audius.co/v1/tracks/search?query=${enc(eff)}&app_name=resonance&limit=8`
            : "https://api.audius.co/v1/tracks/trending?app_name=resonance&limit=8")
            .then((r) => r.json())
            .then((j) => (j.data || []).map((o) => ({
              id: `audius_${o.id}`, title: o.title || "Untitled", artist: o.user?.name || "Independent Artist",
              album: `Audius · ${o.genre || "Music"}`, genre: o.genre || "Audius", duration: o.duration || 0,
              src: `https://api.audius.co/v1/tracks/${o.id}/stream?app_name=resonance`,
              art: o.artwork?.["480x480"] || o.artwork?.["150x150"] || DEMO_TRACKS[0].art,
              isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "FULL", dateAdded: Date.now()
            }))),
          fetch(`https://itunes.apple.com/search?term=${enc(eff || "A.R. Rahman")}&media=music&entity=song&limit=8`)
            .then((r) => r.json())
            .then((j) => (j.results || []).filter((o) => o.previewUrl).map((o) => ({
              id: `itunes_${o.trackId}`, title: o.trackName || "Untitled", artist: o.artistName || "Unknown Artist",
              album: o.collectionName || "Single", genre: o.primaryGenreName || "Music", duration: 30,
              src: o.previewUrl, art: (o.artworkUrl100 || "").replace("100x100bb", "600x600bb") || DEMO_TRACKS[2].art,
              isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "30S", dateAdded: Date.now()
            }))),
          fetch(eff
            ? `https://de1.api.radio-browser.info/json/stations/search?name=${enc(eff)}&hidebroken=true&order=votes&reverse=true&limit=6`
            : "https://de1.api.radio-browser.info/json/stations/topvote/6")
            .then((r) => r.json())
            .then((arr) => (arr || []).filter((o) => (o.url_resolved || o.url || "").startsWith("http")).map((o) => ({
              id: `radio_${o.stationuuid}`, title: (o.name || "Radio Station").trim(),
              artist: `${o.country || "Global"} · ${(o.tags || "Radio").split(",")[0].trim() || "Radio"}`,
              album: "Live Internet Radio", genre: (o.tags || "Radio").split(",")[0].trim() || "Radio", duration: 0,
              src: o.url_resolved || o.url, art: o.favicon?.startsWith("http") ? o.favicon : DEMO_TRACKS[1].art,
              isDemo: false, isOnline: true, isLiveStream: true, sourceLabel: "LIVE", dateAdded: Date.now()
            }))),
          fetch(`https://archive.org/advancedsearch.php?q=${enc(`mediatype:audio AND (${eff || "jazz"}) AND format:MP3`)}&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year&sort%5B%5D=downloads+desc&rows=6&output=json`)
            .then((r) => r.json())
            .then((j) => (j.response?.docs || []).map((d) => ({
              id: `archive_${d.identifier}`, title: d.title || d.identifier,
              artist: Array.isArray(d.creator) ? d.creator.join(", ") : (d.creator || "Internet Archive"),
              album: "Internet Archive", genre: "Public Domain", duration: 0,
              src: `archive://${d.identifier}`, art: `https://archive.org/services/img/${d.identifier}`,
              isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "ARCHIVE", dateAdded: Date.now()
            })))
        ];
        if (state.jamendoClientId.trim()) {
          jobs.push(
            fetch(`https://api.jamendo.com/v3.0/tracks/?client_id=${enc(state.jamendoClientId.trim())}&format=json&limit=6&audioformat=mp32${eff ? `&search=${enc(eff)}` : "&order=popularity_week"}`)
              .then((r) => r.json())
              .then((j) => (j.results || []).filter((o) => o.audio).map((o) => ({
                id: `jamendo_${o.id}`, title: o.name || "Untitled", artist: o.artist_name || "Jamendo Artist",
                album: o.album_name || "Creative Commons", genre: "Creative Commons", duration: o.duration || 0,
                src: o.audio, art: o.image || DEMO_TRACKS[2].art,
                isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "CC-FULL", dateAdded: Date.now()
              })))
          );
        }
        const settled = await Promise.allSettled(jobs);
        const lists = settled.filter((s) => s.status === "fulfilled").map((s) => s.value);
        tracks = interleave(lists);
      } else if (src === "audius") {
        const url = q
          ? `https://api.audius.co/v1/tracks/search?query=${encodeURIComponent(q)}&app_name=resonance&limit=20`
          : `https://api.audius.co/v1/tracks/trending?app_name=resonance&limit=20${genre && genre !== "All" ? `&genre=${encodeURIComponent(genre)}` : ""}`;
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        tracks = (json.data || []).map((o) => ({
          id: `audius_${o.id}`,
          title: o.title || "Untitled",
          artist: o.user?.name || "Independent Artist",
          album: `Audius · ${o.genre || "Music"}`,
          genre: o.genre || "Audius",
          duration: o.duration || 0,
          src: `https://api.audius.co/v1/tracks/${o.id}/stream?app_name=resonance`,
          art: o.artwork?.["480x480"] || o.artwork?.["150x150"] || DEMO_TRACKS[0].art,
          isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "FULL", dateAdded: Date.now()
        }));
      } else if (src === "archive") {
        const term = q || genre || "jazz";
        const query = `mediatype:audio AND (${term}) AND format:MP3`;
        const url = `https://archive.org/advancedsearch.php?q=${encodeURIComponent(query)}&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year&sort%5B%5D=downloads+desc&rows=20&output=json`;
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        tracks = (json.response?.docs || []).map((d) => {
          const creator = Array.isArray(d.creator) ? d.creator.join(", ") : (d.creator || "Internet Archive");
          return {
            id: `archive_${d.identifier}`,
            title: d.title || d.identifier,
            artist: d.year ? `${creator} · ${d.year}` : creator,
            album: "Internet Archive",
            genre: "Public Domain",
            duration: 0,
            src: `archive://${d.identifier}`,
            art: `https://archive.org/services/img/${d.identifier}`,
            isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "ARCHIVE", dateAdded: Date.now()
          };
        });
      } else if (src === "radio") {
        const url = q
          ? `https://de1.api.radio-browser.info/json/stations/search?name=${encodeURIComponent(q)}&hidebroken=true&order=votes&reverse=true&limit=20`
          : "https://de1.api.radio-browser.info/json/stations/topvote/20";
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const arr = await res.json();
        tracks = (arr || []).filter((o) => (o.url_resolved || o.url || "").startsWith("http")).map((o) => ({
          id: `radio_${o.stationuuid}`,
          title: (o.name || "Radio Station").trim(),
          artist: `${o.country || "Global"} · ${(o.tags || "Radio").split(",")[0].trim() || "Radio"}`,
          album: "Live Internet Radio",
          genre: (o.tags || "Radio").split(",")[0].trim() || "Radio",
          duration: 0,
          src: o.url_resolved || o.url,
          art: o.favicon && o.favicon.startsWith("http") ? o.favicon : DEMO_TRACKS[1].art,
          isDemo: false, isOnline: true, isLiveStream: true, sourceLabel: "LIVE", dateAdded: Date.now()
        }));
      } else if (src === "jamendo") {
        if (!state.jamendoClientId.trim()) {
          state.discoverResults = [];
          state.discoverLoading = false;
          renderDiscover();
          return;
        }
        const searchParam = q ? `&search=${encodeURIComponent(q)}` : "&order=popularity_week";
        const url = `https://api.jamendo.com/v3.0/tracks/?client_id=${encodeURIComponent(state.jamendoClientId.trim())}&format=json&limit=20&audioformat=mp32${searchParam}`;
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        tracks = (json.results || []).filter((o) => o.audio).map((o) => ({
          id: `jamendo_${o.id}`,
          title: o.name || "Untitled",
          artist: o.artist_name || "Jamendo Artist",
          album: o.album_name || "Creative Commons",
          genre: "Creative Commons",
          duration: o.duration || 0,
          src: o.audio,
          art: o.image || DEMO_TRACKS[2].art,
          isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "CC-FULL", dateAdded: Date.now()
        }));
      } else if (src === "itunes") {
        const term = q || genre || "A.R. Rahman";
        const res = await fetch(`https://itunes.apple.com/search?term=${encodeURIComponent(term)}&media=music&entity=song&limit=20`);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        tracks = (json.results || []).filter((o) => o.previewUrl).map((o) => ({
          id: `itunes_${o.trackId}`,
          title: o.trackName || "Untitled",
          artist: o.artistName || "Unknown Artist",
          album: o.collectionName || "Single",
          genre: o.primaryGenreName || "Music",
          duration: 30,
          src: o.previewUrl,
          art: (o.artworkUrl100 || "").replace("100x100bb", "600x600bb") || DEMO_TRACKS[2].art,
          isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "30S", dateAdded: Date.now()
        }));
      } else if (src === "spotify") {
        if (!state.spotifyToken) {
          state.discoverResults = [];
          state.discoverLoading = false;
          renderDiscover();
          return;
        }
        const res = await fetch("https://api.spotify.com/v1/me/playlists?limit=20", {
          headers: { Authorization: `Bearer ${state.spotifyToken}` }
        });
        if (res.status === 401) {
          state.spotifyToken = "";
          saveState();
          state.discoverError = "Spotify session expired — please reconnect.";
          state.discoverLoading = false;
          renderDiscover();
          return;
        }
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        tracks = (json.items || [])
          .filter((p) => !q || p.name.toLowerCase().includes(q.toLowerCase()))
          .map((p) => ({
            id: `spotify_pl_${p.id}`,
            title: p.name,
            artist: `${p.tracks?.total || 0} songs · by ${p.owner?.display_name || "You"}`,
            album: "Spotify Playlist",
            genre: "Spotify",
            duration: 0,
            src: "",
            externalUrl: p.external_urls?.spotify || "https://open.spotify.com",
            art: p.images?.[0]?.url || DEMO_TRACKS[0].art,
            isDemo: false, isOnline: true, isLiveStream: false, sourceLabel: "SPOTIFY", dateAdded: Date.now()
          }));
      }
      state.discoverResults = tracks;
    } catch (err) {
      state.discoverError = err?.message || "Could not reach catalog API.";
      state.discoverResults = [];
    } finally {
      state.discoverLoading = false;
      renderDiscover();
    }
  }

  function renderDiscoverAuthPanel() {
    const panel = $("discoverAuthPanel");
    panel.innerHTML = "";

    if (state.discoverSource === "jamendo") {
      panel.classList.remove("hidden");
      panel.innerHTML = `
        <strong class="mono-bold">JAMENDO CLIENT ID</strong>
        <p class="editorial-sm">Get a free key at <strong>devportal.jamendo.com</strong> to stream full-length Creative Commons songs.</p>
        <div class="discover-search-row">
          <input id="jamendoInlineInput" class="dialog-input" type="text" value="${state.jamendoClientId}" placeholder="Paste client_id…" />
          <button id="jamendoInlineSave" class="cta-cut small" type="button">SAVE</button>
        </div>
      `;
      panel.querySelector("#jamendoInlineSave").addEventListener("click", () => {
        state.jamendoClientId = panel.querySelector("#jamendoInlineInput").value.trim();
        $("settingsJamendoInput").value = state.jamendoClientId;
        saveState();
        fetchDiscoverCatalog();
      });
      return;
    }

    if (state.discoverSource === "spotify") {
      panel.classList.remove("hidden");
      const redirectUri = window.location.origin + window.location.pathname;
      if (state.spotifyToken) {
        panel.innerHTML = `
          <div class="row-between">
            <span class="ink-stamp green tiny-stamp">CONNECTED</span>
            <button id="spotifyLogoutBtn" class="btn-plate" style="padding:5px 10px" type="button">DISCONNECT</button>
          </div>
          <p class="editorial-sm">Showing your personal Spotify playlists. Tap any playlist to open it in Spotify.</p>
        `;
        panel.querySelector("#spotifyLogoutBtn").addEventListener("click", () => {
          state.spotifyToken = "";
          saveState();
          fetchDiscoverCatalog();
        });
      } else {
        panel.innerHTML = `
          <strong class="mono-bold">CONNECT SPOTIFY (OAUTH 2.0 PKCE)</strong>
          <p class="editorial-sm">Add Redirect URI <code>${redirectUri}</code> inside your Spotify Developer app, then enter your Client ID:</p>
          <div class="discover-search-row">
            <input id="spotifyInlineInput" class="dialog-input" type="text" value="${state.spotifyClientId}" placeholder="Spotify Client ID…" />
            <button id="spotifyConnectBtn" class="cta-cut small" type="button">CONNECT</button>
          </div>
        `;
        panel.querySelector("#spotifyConnectBtn").addEventListener("click", () => {
          const cid = panel.querySelector("#spotifyInlineInput").value.trim();
          $("settingsSpotifyInput").value = cid;
          startSpotifyPkceLogin(cid);
        });
      }
      return;
    }

    panel.classList.add("hidden");
  }

  function renderDiscover() {
    const meta = DISCOVER_SOURCES[state.discoverSource];
    $("discoverSubtitle").textContent = meta.subtitle;
    $("discoverSearchInput").placeholder = meta.placeholder;
    $("discoverNoticeText").textContent = meta.notice;

    const srcRow = $("discoverSourceChips");
    srcRow.innerHTML = "";
    Object.entries(DISCOVER_SOURCES).forEach(([key, info]) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.discoverSource === key ? " selected" : ""}`;
      b.textContent = info.label;
      b.addEventListener("click", () => {
        if (state.discoverSource === key) return;
        state.discoverSource = key;
        state.discoverQuery = "";
        $("discoverSearchInput").value = "";
        state.discoverGenre = info.chips[0];
        fetchDiscoverCatalog();
      });
      srcRow.appendChild(b);
    });

    const genreRow = $("discoverGenreChips");
    genreRow.innerHTML = "";
    meta.chips.forEach((chip) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.discoverGenre === chip ? " selected" : ""}`;
      b.textContent = chip;
      b.addEventListener("click", () => {
        state.discoverGenre = chip;
        if (state.discoverSource === "all") state.discoverQuery = chip === "Trending" ? "" : chip;
        else if (state.discoverSource === "audius" || state.discoverSource === "spotify") state.discoverQuery = "";
        else if (state.discoverSource === "radio") state.discoverQuery = chip === "Top" ? "" : chip;
        else if (state.discoverSource === "jamendo") state.discoverQuery = chip === "Popular" ? "" : chip;
        else state.discoverQuery = chip;
        $("discoverSearchInput").value = state.discoverQuery;
        fetchDiscoverCatalog();
      });
      genreRow.appendChild(b);
    });

    renderDiscoverAuthPanel();

    const resultsEl = $("discoverResults");
    resultsEl.innerHTML = "";
    if (state.discoverLoading) {
      resultsEl.innerHTML = `<p class="mono-sub" style="text-align:center;padding:28px 0;">LOADING ${meta.label.toUpperCase()}…</p>`;
      return;
    }
    if (state.discoverError) {
      const errBox = document.createElement("div");
      errBox.className = "paper-sheet eq-plate";
      errBox.innerHTML = `<p class="editorial-sm">${state.discoverError}</p>`;
      const retry = document.createElement("button");
      retry.className = "cta-cut small";
      retry.textContent = "RETRY";
      retry.addEventListener("click", fetchDiscoverCatalog);
      errBox.appendChild(retry);
      resultsEl.appendChild(errBox);
      return;
    }
    if (!state.discoverResults.length) {
      const msg = (state.discoverSource === "jamendo" && !state.jamendoClientId) ||
                  (state.discoverSource === "spotify" && !state.spotifyToken)
        ? ""
        : "NO RESULTS FOUND. TRY ANOTHER SEARCH OR GENRE.";
      if (msg) resultsEl.innerHTML = `<p class="mono-sub" style="text-align:center;padding:20px 0;">${msg}</p>`;
      return;
    }
    state.discoverResults.forEach((tr, idx) => resultsEl.appendChild(renderTrackRow(tr, state.discoverResults, idx, null)));
  }

  function renderPlaylists() {
    const byId = new Map(allKnownTracks().map((t) => [t.id, t]));
    const overview = $("playlistsOverview");
    const detail = $("playlistDetail");

    if (!state.selectedPlaylistId) {
      overview.classList.remove("hidden");
      detail.classList.add("hidden");
      const wrap = $("playlistsContainer");
      wrap.innerHTML = "";

      const favTracks = allKnownTracks().filter((t) => state.favorites.has(t.id));
      const favCard = document.createElement("div");
      favCard.className = "playlist-card";
      favCard.innerHTML = `
        <div class="playlist-cover">♥</div>
        <div class="playlist-info"><strong>Favorites</strong><span>${fmtTrackCount(favTracks.length)}</span></div>
        <button class="icon-btn" type="button" aria-label="Play favorites">▶</button>
      `;
      favCard.addEventListener("click", (e) => {
        if (e.target.closest("button") && favTracks.length) { loadAndPlay(favTracks, 0, true); return; }
        state.selectedPlaylistId = "__favorites__";
        renderPlaylists();
      });
      wrap.appendChild(favCard);

      state.playlists.forEach((pl) => {
        const tracks = pl.trackIds.map((id) => byId.get(id)).filter(Boolean);
        const card = document.createElement("div");
        card.className = "playlist-card";
        card.innerHTML = `
          <div class="playlist-cover">${tracks[0] ? `<img src="${tracks[0].art || DEMO_TRACKS[0].art}" alt="" />` : "♫"}</div>
          <div class="playlist-info"><strong>${pl.name}</strong><span>${fmtTrackCount(tracks.length)}</span></div>
          <button class="icon-btn" type="button" aria-label="Play ${pl.name}">▶</button>
        `;
        card.addEventListener("click", (e) => {
          if (e.target.closest("button") && tracks.length) { loadAndPlay(tracks, 0, true); return; }
          state.selectedPlaylistId = pl.id;
          renderPlaylists();
        });
        wrap.appendChild(card);
      });
      return;
    }

    overview.classList.add("hidden");
    detail.classList.remove("hidden");
    const isFav = state.selectedPlaylistId === "__favorites__";
    const pl = state.playlists.find((p) => p.id === state.selectedPlaylistId);
    const items = isFav
      ? allKnownTracks().filter((t) => state.favorites.has(t.id))
      : (pl ? pl.trackIds.map((id) => byId.get(id)).filter(Boolean) : []);

    $("playlistDetailTitle").textContent = (isFav ? "FAVORITES" : (pl?.name || "PLAYLIST")).toUpperCase();
    $("playlistDetailCount").textContent = fmtTrackCount(items.length);
    $("playlistRenameBtn").classList.toggle("hidden", isFav);
    $("playlistDeleteBtn").classList.toggle("hidden", isFav);
    $("playPlaylistBtn").onclick = () => { if (items.length) loadAndPlay(items, 0, true); };

    const listEl = $("playlistTracksList");
    listEl.innerHTML = "";
    if (!items.length) {
      listEl.innerHTML = `<p class="mono-sub" style="text-align:center;padding:24px 0;">NO TRACKS YET. TAP ＋ ON ANY SONG.</p>`;
      return;
    }
    items.forEach((tr, idx) => {
      listEl.appendChild(renderTrackRow(tr, items, idx, isFav ? null : (removeId) => {
        pl.trackIds = pl.trackIds.filter((x) => x !== removeId);
        saveState();
        renderPlaylists();
      }));
    });
  }

  function renderEqualizer() {
    $("eqEnabledToggle").checked = state.eqEnabled;
    $("eqStatusText").textContent = state.eqEnabled ? "LIVE WEB AUDIO API ACTIVE" : "EQUALIZER BYPASSED";

    const presetRow = $("eqPresetChips");
    presetRow.innerHTML = "";
    EQ_PRESETS.forEach((p) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.eqPreset === p.id ? " selected" : ""}`;
      b.textContent = p.name;
      b.disabled = !state.eqEnabled;
      b.addEventListener("click", () => {
        state.eqPreset = p.id;
        state.eqBands = [...p.bands];
        state.bassBoost = p.bass;
        applyEqToGraph();
        saveState();
        renderEqualizer();
      });
      presetRow.appendChild(b);
    });

    const bandsWrap = $("eqBandsContainer");
    bandsWrap.innerHTML = "";
    EQ_FREQS.forEach((freq, idx) => {
      const row = document.createElement("div");
      row.className = "eq-band-row";
      const db = state.eqBands[idx] * 12;
      const valText = `${db > 0.05 ? "+" : ""}${db.toFixed(1)} dB`;
      row.innerHTML = `
        <div class="eq-label-row">
          <span>${fmtFreq(freq)}</span>
          <span class="stamp-val">${valText}</span>
        </div>
        <input type="range" min="-1" max="1" step="0.02" value="${state.eqBands[idx]}" aria-label="${fmtFreq(freq)} equalizer band" ${state.eqEnabled ? "" : "disabled"} />
      `;
      const slider = row.querySelector("input");
      const valEl = row.querySelector(".stamp-val");
      slider.addEventListener("input", () => {
        state.eqPreset = "custom";
        state.eqBands[idx] = parseFloat(slider.value);
        const ndb = state.eqBands[idx] * 12;
        valEl.textContent = `${ndb > 0.05 ? "+" : ""}${ndb.toFixed(1)} dB`;
        applyEqToGraph();
        saveState();
        document.querySelectorAll("#eqPresetChips .chip").forEach((c) => c.classList.remove("selected"));
      });
      bandsWrap.appendChild(row);
    });

    $("bassBoostSlider").value = state.bassBoost;
    $("bassBoostSlider").disabled = !state.eqEnabled;
    $("bassBoostValue").textContent = `${Math.round(state.bassBoost * 100)}%`;
    $("speedSlider").value = state.speed;
    $("speedValue").textContent = `${state.speed.toFixed(2)}x`;

    renderVizStyleChips("eqVizStyles");
    renderVizStyleChips("npVizStyles");
    renderVizStyleChips("settingsVizChips");
  }

  function renderVizStyleChips(containerId) {
    const el = $(containerId);
    if (!el) return;
    el.innerHTML = "";
    VIZ_STYLES.forEach((st) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.vizStyle === st.id ? " selected" : ""}`;
      b.textContent = st.label;
      b.addEventListener("click", () => {
        state.vizStyle = st.id;
        saveState();
        renderVizStyleChips("eqVizStyles");
        renderVizStyleChips("npVizStyles");
        renderVizStyleChips("settingsVizChips");
      });
      el.appendChild(b);
    });
  }

  function renderSettings() {
    const themeWrap = $("themeChips");
    themeWrap.innerHTML = "";
    [{ id: "desk", label: "Dark Desk" }, { id: "paper", label: "Warm Paper" }].forEach((m) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = `chip${state.theme === m.id ? " selected" : ""}`;
      b.textContent = m.label;
      b.addEventListener("click", () => { state.theme = m.id; applyTheme(); saveState(); renderSettings(); });
      themeWrap.appendChild(b);
    });
    $("showDemoToggle").checked = state.showDemo;
    $("settingsJamendoInput").value = state.jamendoClientId;
    $("settingsSpotifyInput").value = state.spotifyClientId;
  }

  // Synced / Auto-Generated Lyrics (LRCLIB) & Non-Copyrighted Companion Video (Archive.org MP4)
  let currentLyrics = { badge: "", trackId: null, lines: [] };
  let currentVideoTrackId = null;
  let videoSkipIndex = 0;

  function parseLrcText(raw) {
    const out = [];
    const rx = /^\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)$/;
    raw.split(/\r?\n/).forEach((line) => {
      const m = line.trim().match(rx);
      if (!m) return;
      const ms = m[3] ? (m[3].length === 1 ? +m[3] * 100 : (m[3].length === 2 ? +m[3] * 10 : +m[3])) : 0;
      const text = (m[4] || "").trim();
      if (text) out.push({ t: (+m[1] * 60 + +m[2]) + ms / 1000, text });
    });
    return out.sort((a, b) => a.t - b.t);
  }

  function demoLyricsFor(tr) {
    const map = {
      demo_amber_drift: [
        { t: 0, text: "Warm amber glass against the evening sky" },
        { t: 4.5, text: "Low resonant chords go drifting softly by" },
        { t: 9.5, text: "No static noise, just analog and light" },
        { t: 14.5, text: "Open waves carrying us through the night" }
      ],
      demo_midnight_cassette: [
        { t: 0, text: "Rain on the glass, tape rolling slow" },
        { t: 4.2, text: "Streetlamps flicker in a golden glow" },
        { t: 9.0, text: "Brushed snare steady in the quiet room" },
        { t: 13.8, text: "Lo-fi memories spinning past the moon" }
      ],
      demo_pine_echo: [
        { t: 0, text: "Cedar mist rising over quiet pines" },
        { t: 4.5, text: "Gentle echoes woven through the morning lines" },
        { t: 9.5, text: "Open sky breathing calm and clear" },
        { t: 14.5, text: "Simple acoustic notes floating near" }
      ]
    };
    return { badge: "ORIGINAL · DEMO", trackId: tr.id, lines: map[tr.id] || map.demo_pine_echo };
  }

  function autoGeneratedLyricsFor(tr) {
    const genre = tr.genre || "sound";
    const dur = Math.max(20, tr.duration || 60);
    const phrases = [
      `♪ ${tr.title} — ${tr.artist}`,
      `Let the ${genre} frequency fill the space`,
      "Warm tape echoes slowing down the pace",
      "No ads, no static, just an open wave",
      "Every chord remembered, every note we save",
      "♪ Instrumental passage — listen closely"
    ];
    return {
      badge: "AUTO-GENERATED",
      trackId: tr.id,
      lines: phrases.map((text, i) => ({ t: (dur / phrases.length) * i, text }))
    };
  }

  async function loadLyricsForTrack(tr) {
    if (!tr || currentLyrics.trackId === tr.id) { renderLyricsList(); return; }
    $("npLyricsBadge").textContent = "LOADING…";
    $("npLyricsTrack").textContent = tr.title.toUpperCase();
    $("npLyricsList").innerHTML = `<p class="mono-sub">SEARCHING LRCLIB…</p>`;
    if (tr.isDemo) {
      currentLyrics = demoLyricsFor(tr);
      renderLyricsList();
      return;
    }
    try {
      const q = `${tr.title} ${tr.artist}`.trim();
      const res = await fetch(`https://lrclib.net/api/search?q=${encodeURIComponent(q)}`);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const arr = await res.json();
      const pick = arr.find((x) => x.syncedLyrics) || arr.find((x) => x.plainLyrics);
      if (pick?.syncedLyrics) {
        currentLyrics = { badge: "SYNCED · LRCLIB", trackId: tr.id, lines: parseLrcText(pick.syncedLyrics) };
      } else if (pick?.plainLyrics) {
        currentLyrics = {
          badge: "PLAIN · LRCLIB",
          trackId: tr.id,
          lines: pick.plainLyrics.split(/\r?\n/).filter((l) => l.trim()).map((text) => ({ t: -1, text: text.trim() }))
        };
      } else {
        currentLyrics = autoGeneratedLyricsFor(tr);
      }
    } catch {
      currentLyrics = autoGeneratedLyricsFor(tr);
    }
    renderLyricsList();
  }

  function renderLyricsList() {
    $("npLyricsBadge").textContent = currentLyrics.badge || "LYRICS";
    $("npLyricsTrack").textContent = (currentTrack()?.title || "").toUpperCase();
    const wrap = $("npLyricsList");
    wrap.innerHTML = "";
    const now = audio.currentTime || 0;
    let activeIdx = -1;
    currentLyrics.lines.forEach((ln, i) => { if (ln.t >= 0 && ln.t <= now) activeIdx = i; });
    currentLyrics.lines.forEach((ln, i) => {
      const p = document.createElement("p");
      p.className = `lyric-line${i === activeIdx ? " active" : ""}`;
      p.textContent = ln.text;
      if (ln.t >= 0) p.addEventListener("click", () => { audio.currentTime = ln.t; });
      wrap.appendChild(p);
    });
  }

  async function loadCompanionVideo(tr, nextClip = false) {
    if (!tr) return;
    if (!nextClip && currentVideoTrackId === tr.id && $("npVideoEl").src) return;
    if (nextClip) videoSkipIndex += 1; else videoSkipIndex = 0;
    currentVideoTrackId = tr.id;
    const videoEl = $("npVideoEl");
    const statusEl = $("npVideoStatus");
    const titleEl = $("npVideoTitle");
    videoEl.classList.add("hidden");
    statusEl.classList.remove("hidden");
    statusEl.textContent = "SEARCHING ARCHIVE.ORG PUBLIC-DOMAIN VIDEOS…";
    titleEl.textContent = "";

    const kw = (tr.genre || "").toLowerCase().includes("ambient") ? "nature OR forest OR ocean"
      : (tr.genre || "").toLowerCase().includes("jazz") ? "jazz OR city OR night"
      : (tr.genre || "").toLowerCase().includes("electronic") ? "abstract OR space OR light"
      : "nature OR ocean OR sky OR jazz";
    try {
      const q = `mediatype:movies AND collection:(prelinger OR opensource_movies) AND format:"MPEG4" AND (${kw})`;
      const sRes = await fetch(`https://archive.org/advancedsearch.php?q=${encodeURIComponent(q)}&fl%5B%5D=identifier&fl%5B%5D=title&sort%5B%5D=downloads+desc&rows=12&output=json`);
      const sJson = await sRes.json();
      const docs = sJson.response?.docs || [];
      if (!docs.length) throw new Error("No public-domain videos found.");
      const start = videoSkipIndex % docs.length;
      const ordered = [...docs.slice(start), ...docs.slice(0, start)];
      for (const d of ordered.slice(0, 6)) {
        const mRes = await fetch(`https://archive.org/metadata/${encodeURIComponent(d.identifier)}`);
        const mJson = await mRes.json();
        const mp4 = (mJson.files || []).find((f) =>
          typeof f.name === "string" && f.name.toLowerCase().endsWith(".mp4") && (+f.size || 9e9) < 45_000_000
        );
        if (mp4) {
          const url = `https://archive.org/download/${d.identifier}/${mp4.name.split("/").map(encodeURIComponent).join("/")}`;
          videoEl.src = url;
          videoEl.classList.remove("hidden");
          statusEl.classList.add("hidden");
          titleEl.textContent = d.title || d.identifier;
          videoEl.play().catch(() => {});
          return;
        }
      }
      throw new Error("Could not resolve playable MP4 clip.");
    } catch (err) {
      statusEl.textContent = err?.message || "Video unavailable.";
    }
  }

  function renderPlayerChrome() {
    const tr = currentTrack();
    if (!tr) return;
    const art = tr.art || DEMO_TRACKS[0].art;
    $("miniArtwork").src = art;
    $("miniTitle").textContent = tr.title;
    $("miniArtist").textContent = tr.artist;
    $("miniFavBtn").textContent = state.favorites.has(tr.id) ? "♥" : "♡";
    $("miniFavBtn").classList.toggle("active", state.favorites.has(tr.id));
    $("miniPlayBtn").textContent = state.isPlaying ? "❚❚" : "▶";

    $("npBadge").textContent = tr.isDemo ? "BUNDLED DEMO · 44.1 KHZ" : (tr.sourceLabel || "LOCAL AUDIO");
    $("npAlbum").textContent = tr.album;
    $("npArtwork").src = art;
    $("npTitle").textContent = tr.title;
    $("npArtist").textContent = `${tr.artist} · ${tr.genre}`;
    $("npFavBtn").textContent = state.favorites.has(tr.id) ? "♥" : "♡";
    $("npFavBtn").classList.toggle("active", state.favorites.has(tr.id));
    $("playPauseBtn").textContent = state.isPlaying ? "❚❚" : "▶";
    $("shuffleBtn").classList.toggle("active", state.shuffle);
    $("repeatBtn").classList.toggle("active", state.repeat !== "off");
    $("repeatBtn").textContent = state.repeat === "one" ? "↻₁" : "↻";
    $("npSpeedBtn").textContent = `${state.speed}x`;
    $("npTimerBtn").textContent = state.sleepRemainingSec > 0 ? fmtTime(state.sleepRemainingSec) : "TIMER";
    $("npTimerBtn").classList.toggle("active", state.sleepRemainingSec > 0);
    $("durationLabel").textContent = tr.isLiveStream ? "RADIO" : fmtTime(audio.duration || tr.duration);

    $("npCoverFrame").classList.toggle("hidden", state.npView !== "cover");
    $("npLyricsWrap").classList.toggle("hidden", state.npView !== "lyrics");
    $("npVideoWrap").classList.toggle("hidden", state.npView !== "video");
    $("npVizWrap").classList.toggle("hidden", state.npView !== "viz");
    $("npQueueWrap").classList.toggle("hidden", state.npView !== "queue");
    $("npQueueToggleBtn").classList.toggle("active", state.npView === "queue");
    document.querySelectorAll(".np-mode-strip .chip").forEach((c) => {
      c.classList.toggle("selected", c.dataset.npview === state.npView);
    });

    if (state.npView === "lyrics") loadLyricsForTrack(tr);
    if (state.npView === "video") loadCompanionVideo(tr, false);

    const qList = $("npQueueList");
    qList.innerHTML = "";
    state.queue.forEach((qt, idx) => qList.appendChild(renderTrackRow(qt, state.queue, idx, null)));
  }

  function renderAll() {
    applyTheme();
    renderKpis();
    renderLibrary();
    renderPlaylists();
    renderEqualizer();
    renderSettings();
    renderPlayerChrome();
  }

  // Dialogs
  function openDialog(title, bodyEl, actions) {
    $("dialogTitle").textContent = title.toUpperCase();
    const body = $("dialogBody"); body.innerHTML = ""; body.appendChild(bodyEl);
    const act = $("dialogActions"); act.innerHTML = "";
    actions.forEach((a) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = a.primary ? "cta-cut small" : "btn-plate";
      btn.textContent = a.label;
      btn.addEventListener("click", () => a.onClick(closeDialog));
      act.appendChild(btn);
    });
    $("dialogOverlay").classList.remove("hidden");
  }
  const closeDialog = () => $("dialogOverlay").classList.add("hidden");

  function openPlaylistNameDialog(title, initial, confirmLabel, onSave) {
    const input = document.createElement("input");
    input.className = "dialog-input"; input.value = initial; input.placeholder = "e.g. Evening Drive";
    openDialog(title, input, [
      { label: "CANCEL", onClick: (c) => c() },
      { label: confirmLabel, primary: true, onClick: (c) => { const v = input.value.trim(); if (v) { onSave(v); c(); } } }
    ]);
    setTimeout(() => input.focus(), 50);
  }

  function openAddToPlaylistDialog(track) {
    const wrap = document.createElement("div"); wrap.className = "dialog-list";
    const newBtn = document.createElement("button");
    newBtn.className = "dialog-list-item"; newBtn.textContent = "＋ CREATE NEW PLAYLIST";
    newBtn.addEventListener("click", () => {
      openPlaylistNameDialog("New Playlist", "", "CREATE", (name) => {
        state.playlists.push({ id: `pl_${Date.now()}`, name, trackIds: [track.id] });
        rememberOnlineTrack(track);
        saveState();
        renderAll();
      });
    });
    wrap.appendChild(newBtn);
    state.playlists.forEach((pl) => {
      const b = document.createElement("button");
      b.className = "dialog-list-item";
      b.textContent = `${pl.name.toUpperCase()} (${pl.trackIds.length})`;
      b.addEventListener("click", () => {
        if (!pl.trackIds.includes(track.id)) pl.trackIds.push(track.id);
        rememberOnlineTrack(track);
        saveState();
        renderAll();
        closeDialog();
      });
      wrap.appendChild(b);
    });
    openDialog(`Add "${track.title}"`, wrap, [{ label: "CLOSE", onClick: (c) => c() }]);
  }

  function openSleepTimerDialog() {
    const wrap = document.createElement("div"); wrap.className = "dialog-list";
    [0, 5, 15, 30, 60].forEach((min) => {
      const b = document.createElement("button");
      b.className = "dialog-list-item";
      b.textContent = min === 0 ? "OFF" : `${min} MIN`;
      b.addEventListener("click", () => {
        clearInterval(sleepInterval);
        state.sleepRemainingSec = min * 60;
        if (min > 0) {
          sleepInterval = setInterval(() => {
            state.sleepRemainingSec = Math.max(0, state.sleepRemainingSec - 1);
            if (state.sleepRemainingSec === 0) { clearInterval(sleepInterval); audio.pause(); state.isPlaying = false; }
            renderPlayerChrome();
          }, 1000);
        }
        renderPlayerChrome();
        closeDialog();
      });
      wrap.appendChild(b);
    });
    openDialog("Sleep Timer", wrap, [{ label: "CLOSE", onClick: (c) => c() }]);
  }

  // Visualizer renderer
  function drawVisualizer(canvas) {
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    const w = canvas.width, h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    const orange = "#f78522", sage = "#a4c29f";
    const bins = 26;
    const spectrum = new Array(bins);

    if (analyser && state.isPlaying && !currentTrack()?.isOnline) {
      analyser.getByteFrequencyData(fftData);
      analyser.getByteTimeDomainData(waveData);
      for (let i = 0; i < bins; i++) {
        const idx = Math.floor((i / bins) * (fftData.length * 0.78));
        spectrum[i] = Math.max(0.06, fftData[idx] / 255);
      }
    } else {
      const t = performance.now() / 1000;
      for (let i = 0; i < bins; i++) {
        spectrum[i] = state.isPlaying
          ? 0.25 + 0.5 * Math.abs(Math.sin(t * 2.6 + i * 0.42))
          : 0.08 + 0.04 * Math.sin(t * 1.4 + i * 0.4);
      }
    }

    if (state.vizStyle === "bars") {
      const gap = 4, bw = (w - 24 - gap * (bins - 1)) / bins;
      const base = h * 0.86, maxH = h * 0.7;
      for (let i = 0; i < bins; i++) {
        const bh = Math.max(4, spectrum[i] * maxH);
        const x = 12 + i * (bw + gap);
        ctx.fillStyle = i % 5 === 0 ? sage : orange;
        ctx.fillRect(x, base - bh, bw, bh);
        ctx.fillStyle = "rgba(247,133,34,0.22)";
        ctx.fillRect(x, base + 3, bw, Math.min(h - base - 4, bh * 0.18));
      }
    } else if (state.vizStyle === "wave") {
      ctx.strokeStyle = orange; ctx.lineWidth = 3; ctx.beginPath();
      const mid = h / 2, len = 48;
      for (let i = 0; i < len; i++) {
        const x = 12 + (i / (len - 1)) * (w - 24);
        const v = state.isPlaying ? Math.sin(i * 0.34 + performance.now() / 220) * 0.55 : Math.sin(i * 0.25) * 0.06;
        const y = mid + v * (h * 0.4);
        if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
      }
      ctx.stroke();
    } else {
      const cx = w / 2, cy = h / 2, r0 = Math.min(w, h) * 0.23, maxLen = Math.min(w, h) * 0.21;
      ctx.strokeStyle = sage; ctx.lineWidth = 2; ctx.beginPath(); ctx.arc(cx, cy, r0, 0, Math.PI * 2); ctx.stroke();
      for (let i = 0; i < bins; i++) {
        const ang = (i / bins) * Math.PI * 2 - Math.PI / 2;
        ctx.strokeStyle = i % 2 === 0 ? orange : sage; ctx.lineWidth = 4;
        ctx.beginPath();
        ctx.moveTo(cx + Math.cos(ang) * (r0 + 5), cy + Math.sin(ang) * (r0 + 5));
        ctx.lineTo(cx + Math.cos(ang) * (r0 + 8 + spectrum[i] * maxLen), cy + Math.sin(ang) * (r0 + 8 + spectrum[i] * maxLen));
        ctx.stroke();
      }
    }
  }

  function animate() {
    drawVisualizer($("eqVisualizerCanvas"));
    if (!$("nowPlayingModal").classList.contains("hidden") && state.npView === "viz") {
      drawVisualizer($("npVisualizerCanvas"));
    }
    requestAnimationFrame(animate);
  }

  function switchTab(tab) {
    state.activeTab = tab;
    document.querySelectorAll(".screen").forEach((s) => s.classList.remove("active"));
    $(`tab-${tab}`).classList.add("active");
    document.querySelectorAll(".nav-btn").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
    if (tab === "discover" && !state.discoverLoadedOnce) fetchDiscoverCatalog();
  }

  // Event bindings
  document.querySelectorAll(".nav-btn").forEach((b) => b.addEventListener("click", () => switchTab(b.dataset.tab)));
  $("heroOpenDiscoverBtn").addEventListener("click", () => switchTab("discover"));
  $("heroPlayDemoBtn").addEventListener("click", () => loadAndPlay(DEMO_TRACKS, 0, true));
  $("discoverGoBtn").addEventListener("click", () => { state.discoverQuery = $("discoverSearchInput").value; fetchDiscoverCatalog(); });
  $("discoverSearchInput").addEventListener("keydown", (e) => { if (e.key === "Enter") { state.discoverQuery = $("discoverSearchInput").value; fetchDiscoverCatalog(); } });
  $("searchInput").addEventListener("input", (e) => { state.search = e.target.value; renderLibrary(); });
  $("clearSearchBtn").addEventListener("click", () => { state.search = ""; $("searchInput").value = ""; renderLibrary(); });
  $("playAllBtn").addEventListener("click", () => { const l = filteredTracks(); if (l.length) loadAndPlay(l, 0, true); });
  $("shuffleAllBtn").addEventListener("click", () => { const l = [...filteredTracks()].sort(() => Math.random() - 0.5); if (l.length) loadAndPlay(l, 0, true); });
  $("localFileInput").addEventListener("change", (e) => {
    Array.from(e.target.files || []).forEach((file, i) => {
      state.localTracks.push({
        id: `local_${Date.now()}_${i}`,
        title: file.name.replace(/\.[^.]+$/, ""),
        artist: "Local File", album: "Imported Audio", genre: "Local",
        duration: 0, src: URL.createObjectURL(file),
        art: DEMO_TRACKS[i % DEMO_TRACKS.length].art, isDemo: false, dateAdded: Date.now()
      });
    });
    renderAll();
  });

  $("newPlaylistBtn").addEventListener("click", () => {
    openPlaylistNameDialog("New Playlist", "", "CREATE", (name) => {
      state.playlists.push({ id: `pl_${Date.now()}`, name, trackIds: [] });
      saveState(); renderAll();
    });
  });
  $("playlistBackBtn").addEventListener("click", () => { state.selectedPlaylistId = null; renderPlaylists(); });
  $("playlistRenameBtn").addEventListener("click", () => {
    const pl = state.playlists.find((p) => p.id === state.selectedPlaylistId);
    if (!pl) return;
    openPlaylistNameDialog("Rename Playlist", pl.name, "SAVE", (name) => { pl.name = name; saveState(); renderPlaylists(); });
  });
  $("playlistDeleteBtn").addEventListener("click", () => {
    state.playlists = state.playlists.filter((p) => p.id !== state.selectedPlaylistId);
    state.selectedPlaylistId = null; saveState(); renderAll();
  });

  $("eqEnabledToggle").addEventListener("change", (e) => { state.eqEnabled = e.target.checked; applyEqToGraph(); saveState(); renderEqualizer(); });
  $("bassBoostSlider").addEventListener("input", (e) => {
    state.bassBoost = parseFloat(e.target.value); state.eqPreset = "custom";
    $("bassBoostValue").textContent = `${Math.round(state.bassBoost * 100)}%`; applyEqToGraph(); saveState();
  });
  $("speedSlider").addEventListener("input", (e) => {
    state.speed = parseFloat(e.target.value); audio.playbackRate = state.speed;
    $("speedValue").textContent = `${state.speed.toFixed(2)}x`; $("npSpeedBtn").textContent = `${state.speed}x`; saveState();
  });

  $("saveApiKeysBtn").addEventListener("click", () => {
    state.jamendoClientId = $("settingsJamendoInput").value.trim();
    state.spotifyClientId = $("settingsSpotifyInput").value.trim();
    saveState();
    const btn = $("saveApiKeysBtn");
    btn.textContent = "SAVED ✓";
    setTimeout(() => { btn.textContent = "SAVE KEYS"; }, 1400);
  });

  $("showDemoToggle").addEventListener("change", (e) => { state.showDemo = e.target.checked; saveState(); renderAll(); });
  $("clearHistoryBtn").addEventListener("click", () => { state.recentIds = []; saveState(); renderLibrary(); });

  $("miniOpenArea").addEventListener("click", (e) => { if (e.target.closest("button")) return; $("nowPlayingModal").classList.remove("hidden"); renderPlayerChrome(); });
  $("miniFavBtn").addEventListener("click", () => toggleFav(currentTrack().id));
  $("miniPlayBtn").addEventListener("click", togglePlayPause);
  $("miniNextBtn").addEventListener("click", skipNext);

  $("npCloseBtn").addEventListener("click", () => {
    $("nowPlayingModal").classList.add("hidden");
    const v = $("npVideoEl");
    if (v) v.pause();
  });
  document.querySelectorAll(".np-mode-strip .chip").forEach((chip) => {
    chip.addEventListener("click", () => {
      state.npView = chip.dataset.npview;
      const v = $("npVideoEl");
      if (v && state.npView !== "video") v.pause();
      renderPlayerChrome();
    });
  });
  $("npVideoNextBtn").addEventListener("click", () => loadCompanionVideo(currentTrack(), true));
  $("npArtwork").addEventListener("click", () => { state.npView = "lyrics"; renderPlayerChrome(); });
  $("npOpenFullBtn").addEventListener("click", () => {
    const tr = currentTrack();
    if (!tr) return;
    const cleanArtist = (tr.artist || "").split("·")[0].replace(/Unknown Artist/i, "").trim();
    const enc = encodeURIComponent(`${tr.title} ${cleanArtist}`.trim());
    const wrap = document.createElement("div");
    wrap.className = "dialog-list";
    const note = document.createElement("p");
    note.className = "editorial-sm";
    note.textContent = "Full copyrighted commercial songs open legally in your preferred app:";
    wrap.appendChild(note);
    [
      { label: "Spotify", url: `https://open.spotify.com/search/${enc}` },
      { label: "YouTube Music", url: `https://music.youtube.com/search?q=${enc}` },
      { label: "JioSaavn", url: `https://www.jiosaavn.com/search/song/${enc}` },
      { label: "Apple Music", url: `https://music.apple.com/search?term=${enc}` }
    ].forEach((opt) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "dialog-list-item";
      b.textContent = `${opt.label} ↗`;
      b.addEventListener("click", () => {
        window.open(opt.url, "_blank", "noopener");
        closeDialog();
      });
      wrap.appendChild(b);
    });
    openDialog("Open Full Song", wrap, [{ label: "CLOSE", onClick: (c) => c() }]);
  });
  $("npQueueToggleBtn").addEventListener("click", () => { state.npView = state.npView === "queue" ? "cover" : "queue"; renderPlayerChrome(); });
  $("npFavBtn").addEventListener("click", () => toggleFav(currentTrack().id));
  $("npAddPlBtn").addEventListener("click", () => openAddToPlaylistDialog(currentTrack()));
  $("playPauseBtn").addEventListener("click", togglePlayPause);
  $("prevBtn").addEventListener("click", skipPrev);
  $("nextBtn").addEventListener("click", skipNext);
  $("shuffleBtn").addEventListener("click", () => { state.shuffle = !state.shuffle; saveState(); renderPlayerChrome(); });
  $("repeatBtn").addEventListener("click", () => {
    state.repeat = state.repeat === "off" ? "all" : (state.repeat === "all" ? "one" : "off");
    saveState(); renderPlayerChrome();
  });
  $("npSpeedBtn").addEventListener("click", () => {
    const i = SPEED_STEPS.findIndex((s) => Math.abs(s - state.speed) < 0.05);
    state.speed = SPEED_STEPS[(i + 1) % SPEED_STEPS.length]; audio.playbackRate = state.speed;
    saveState(); renderEqualizer(); renderPlayerChrome();
  });
  $("npTimerBtn").addEventListener("click", openSleepTimerDialog);
  $("npEqJumpBtn").addEventListener("click", () => { $("nowPlayingModal").classList.add("hidden"); switchTab("equalizer"); });
  $("seekSlider").addEventListener("input", (e) => {
    if (currentTrack()?.isLiveStream) return;
    audio.currentTime = (parseFloat(e.target.value) / 1000) * (audio.duration || currentTrack()?.duration || 1);
  });

  window.addEventListener("keydown", (e) => {
    if (e.target.tagName === "INPUT") return;
    if (e.code === "Space") { e.preventDefault(); togglePlayPause(); }
  });

  const updateClock = () => {
    const d = new Date();
    $("statusClock").textContent = `${d.getHours() % 12 || 12}:${d.getMinutes().toString().padStart(2, "0")}`;
  };
  updateClock();
  setInterval(updateClock, 30000);

  state.queue = allTracks();
  audio.src = state.queue[0]?.src || "";
  renderAll();
  handleSpotifyCallbackIfPresent();
  requestAnimationFrame(animate);
})();
