// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 CapCraft contributors

// 3D Dolly: the camera pushes into the outgoing shot as it grows and
// swings a little in perspective, with its edges smearing as it rushes
// past; the incoming shot arrives from deep, unfolding forward into place.
// The two overlap through the middle of the cut so the movement never
// stops.

struct Params { depth: f32 }

const TAPS: i32 = 5;

fn ease_in(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    return q * q;
}

fn ease_out(p: f32) -> f32 {
    let q = 1.0 - clamp(p, 0.0, 1.0);
    return 1.0 - q * q * q;
}

fn soften(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

// The outgoing shot under the push: zoomed toward the middle and turned
// about its upright axis, gathered across a short radial smear.
fn pushed(uv: vec2<f32>, t: f32, amount: f32) -> vec4<f32> {
    let e = ease_in(t);
    let zoom = 1.0 + amount * 2.6 * e;
    let angle = 0.32 * e;
    let xs = (uv.x - 0.5) * 2.0 / zoom;
    let ys = (uv.y - 0.5) * 2.0 / zoom;
    let c = 2.8;
    let sin_a = sin(angle);
    let cos_a = cos(angle);
    let denom = c * cos_a + xs * sin_a;
    let xl = xs * c / select(denom, 0.0001, abs(denom) < 0.0001);
    let depth = xl * sin_a;
    let yl = ys * (c - depth) / c;
    let inside = abs(xl) <= 1.0 && abs(yl) <= 1.0;
    let ux = select(0.5 - xl * 0.5, 0.5 + xl * 0.5, cos_a >= 0.0);
    let tex = clamp(vec2<f32>(ux, 0.5 + yl * 0.5), vec2<f32>(0.0), vec2<f32>(1.0));
    var gathered = vec4<f32>(0.0);
    for (var k = 0; k < TAPS; k++) {
        let f = f32(k) / f32(TAPS - 1);
        let tuv = mix(tex, vec2<f32>(0.5), f * 0.045 * e);
        gathered += from_at(tuv);
    }
    let pic = gathered / f32(TAPS);
    let shade = mix(1.0, 0.6, e) + 0.1 * e;
    let rgb = pic.rgb * clamp(shade, 0.0, 1.0);
    return vec4<f32>(select(vec3<f32>(0.0), rgb, inside), select(0.0, pic.a, inside));
}

// The incoming shot settling forward from depth: small and slightly turned
// at first, unfolding and sharpening until it fills the frame.
fn arrived(uv: vec2<f32>, t: f32, amount: f32) -> vec4<f32> {
    let e = ease_out(t);
    let zoom = mix(1.0 - 0.72 * amount, 1.0, e);
    let angle = 0.26 * (1.0 - e);
    let xs = (uv.x - 0.5) * 2.0 / zoom;
    let ys = (uv.y - 0.5) * 2.0 / zoom;
    let c = 2.8;
    let sin_a = sin(angle);
    let cos_a = cos(angle);
    let denom = c * cos_a + xs * sin_a;
    let xl = xs * c / select(denom, 0.0001, abs(denom) < 0.0001);
    let depth = xl * sin_a;
    let yl = ys * (c - depth) / c;
    let inside = abs(xl) <= 1.0 && abs(yl) <= 1.0;
    let ux = select(0.5 - xl * 0.5, 0.5 + xl * 0.5, cos_a >= 0.0);
    let tex = clamp(vec2<f32>(ux, 0.5 + yl * 0.5), vec2<f32>(0.0), vec2<f32>(1.0));
    var gathered = vec4<f32>(0.0);
    for (var k = 0; k < TAPS; k++) {
        let f = f32(k) / f32(TAPS - 1);
        let tuv = mix(tex, vec2<f32>(0.5), f * 0.05 * (1.0 - e));
        gathered += to_at(tuv);
    }
    let pic = gathered / f32(TAPS);
    let shade = 0.6 + 0.4 * e;
    let rgb = pic.rgb * shade;
    return vec4<f32>(select(vec3<f32>(0.0), rgb, inside), select(0.0, pic.a, inside));
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    if (progress <= 0.0) {
        return from_at(uv);
    }
    if (progress >= 1.0) {
        return to_at(uv);
    }
    let p = clamp(progress, 0.0, 1.0);
    let amount = clamp(params.depth / 100.0, 0.0, 1.5);
    let out_t = clamp(p / 0.68, 0.0, 1.0);
    let in_t = clamp((p - 0.3) / 0.7, 0.0, 1.0);
    let a = pushed(uv, out_t, amount);
    let b = arrived(uv, in_t, amount);
    let w = soften((p - 0.32) / 0.36);
    // Both over each other in light, premultiplied, so neither drops to a
    // dark gap as the outgoing shot rushes past.
    let alpha = mix(a.a, b.a, w);
    let rgb = mix(a.rgb * a.a, b.rgb * b.a, w);
    return vec4<f32>(rgb / max(alpha, 1e-6), alpha);
}
