// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 CapCraft contributors

// 3D Flip: the shots are the two faces of a card turning about its upright
// axis. The outgoing face swings away into shade while the incoming one
// swings round from the far side, both seen through a camera with
// perspective on a dark, softly lit stage.

struct Params { perspective: f32 }

const PI: f32 = 3.14159265;

fn ease(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

fn transition(uv: vec2<f32>, progress: f32) -> vec4<f32> {
    if (progress <= 0.0) {
        return from_at(uv);
    }
    if (progress >= 1.0) {
        return to_at(uv);
    }
    let p = ease(progress);
    let angle = p * PI;
    // The camera's distance in card half-widths: the perspective knob
    // brings it nearer for a stronger fan, further for a flatter turn.
    let c = 2.6 * 100.0 / max(params.perspective, 25.0);
    let xs = (uv.x - 0.5) * 2.0;
    let ys = (uv.y - 0.5) * 2.0;
    let sin_a = sin(angle);
    let cos_a = cos(angle);
    // Where this screen column meets the card in the card's own flat space.
    let denom = c * cos_a + xs * sin_a;
    let xl = xs * c / select(denom, 0.0001, abs(denom) < 0.0001);
    // Perspective shrinks the height as the point recedes from the camera.
    let depth = xl * sin_a;
    let yl = ys * (c - depth) / c;
    let inside = abs(xl) <= 1.0 && abs(yl) <= 1.0;
    let front = cos_a >= 0.0;
    // The back face is printed opposite way round, so it unfolds upright.
    let ux = select(0.5 - xl * 0.5, 0.5 + xl * 0.5, front);
    let tex = vec2<f32>(ux, uv.y);
    let sampled = select(to_at(tex), from_at(tex), front);
    // A face loses light as it turns edge-on, and a soft sheen crosses it.
    let shade = 0.45 + 0.55 * abs(cos_a);
    let glow = 0.08 * sin(p * PI) * (0.5 - 0.5 * xl * sign(cos_a));
    let rgb = sampled.rgb * shade + vec3<f32>(glow);
    let lit = 0.015 + 0.02 * (1.0 - abs(xs)) * (1.0 - abs(ys));
    let stage = vec3<f32>(lit, lit + 0.001, lit + 0.006);
    return vec4<f32>(select(stage, rgb, inside), select(1.0, sampled.a, inside));
}
