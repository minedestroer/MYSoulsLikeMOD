// Port of Player Animator's keyframe sampling (KeyframeAnimationPlayer) for the preview.
// Covers what this mod uses: Emotecraft JSON, degrees, easing on the starting keyframe.
(function (root) {
  const E = {
    LINEAR: f => f, CONSTANT: f => 0,
    SINE: f => 1 - Math.cos(f * Math.PI / 2), QUAD: f => f * f, CUBIC: f => f * f * f,
    QUART: f => f ** 4, QUINT: f => f ** 5,
    EXPO: f => f === 0 ? 0 : Math.pow(2, 10 * (f - 1)), CIRC: f => 1 - Math.sqrt(1 - f * f),
  };
  function ease(name, f) {
    name = (name || 'linear').toUpperCase().replace(/^EASE/, '');
    if (E[name]) return E[name](f);
    const m = name.match(/^(INOUT|IN|OUT)(SINE|QUAD|CUBIC|QUART|QUINT|EXPO|CIRC)$/);
    if (!m) return f;
    const g = E[m[2]];
    if (m[1] === 'IN') return g(f);
    if (m[1] === 'OUT') return 1 - g(1 - f);
    return f < 0.5 ? g(f * 2) / 2 : 1 - g((1 - f) * 2) / 2;
  }
  function compile(json) {
    const e = json.emote, parts = {};
    for (const move of e.moves) {
      for (const [part, axes] of Object.entries(move)) {
        if (part === 'tick' || part === 'easing' || part === 'comment' || part === 'turn') continue;
        for (const [axis, value] of Object.entries(axes)) {
          const list = ((parts[part] ||= {})[axis] ||= []);
          list.push({ tick: move.tick, value, easing: move.easing });
        }
      }
    }
    for (const p of Object.values(parts)) for (const l of Object.values(p)) l.sort((a, b) => a.tick - b.tick);
    return { name: json.name, end: e.endTick, loop: !!e.isLoop, degrees: e.degrees !== false, parts };
  }
  // Returns {part: {axis: value}} at time t (ticks, fractional). Unkeyed axes are absent.
  function sample(anim, t) {
    const out = {};
    for (const [part, axes] of Object.entries(anim.parts)) {
      out[part] = {};
      for (const [axis, keys] of Object.entries(axes)) {
        let i = -1;
        while (i + 1 < keys.length && keys[i + 1].tick <= Math.floor(t)) i++;
        const a = i < 0 ? { tick: 0, value: 0, easing: 'linear' } : keys[i];
        const b = keys[i + 1] || { tick: anim.end, value: a.value };
        const span = b.tick - a.tick;
        out[part][axis] = span <= 0 ? a.value : a.value + (b.value - a.value) * ease(a.easing, (t - a.tick) / span);
      }
    }
    return out;
  }
  const api = { compile, sample };
  if (typeof module !== 'undefined') module.exports = api; else root.PlayerAnim = api;
})(this);
