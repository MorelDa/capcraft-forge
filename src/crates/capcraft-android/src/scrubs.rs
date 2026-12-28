// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 CapCraft contributors

//! Each video's scrub copy, read while the playhead is dragged: written in
//! the background into the project's cache, one at a time, from the moment
//! the video is added or the project opens. Playback reads each video's
//! proxy, a quarter-size H.264 copy written on the same lane just before its
//! scrub copy, which is then read from the proxy; the playhead at rest and the
//! export read the files themselves.
//! See `concat_host::scrub` and `concat_host::proxy`.

use std::collections::{HashMap, HashSet};
use std::path::Path;
use std::sync::{Mutex, OnceLock};
use std::time::SystemTime;

use concat_host::session::Session;
use concat_project::model::MediaKind;

/// One video a copy is made from: its path, size, the range it is read as,
/// whether it is HDR and whether its picture has alpha.
struct Video {
    path: String,
    width: u32,
    height: u32,
    range: Option<concat_media::ColorRange>,
    hdr: bool,
    alpha: bool,
}

/// Whether the video at `path` has alpha, cached by its size and modification time so the
/// once-a-second preparing poll and every edit do not re-open every file through FFmpeg.
fn alpha_of(path: &str) -> bool {
    type Stamp = (u64, Option<SystemTime>);
    static CACHE: OnceLock<Mutex<HashMap<String, (Stamp, bool)>>> = OnceLock::new();
    let cache = CACHE.get_or_init(|| Mutex::new(HashMap::new()));
    let stamp = std::fs::metadata(path)
        .ok()
        .map(|meta| (meta.len(), meta.modified().ok()));
    if let Some(known) = stamp.as_ref() {
        if let Ok(map) = cache.lock() {
            if let Some((held, alpha)) = map.get(path) {
                if held == known {
                    return *alpha;
                }
            }
        }
    }
    let alpha = concat_media::probe(path)
        .ok()
        .and_then(|info| info.video)
        .is_some_and(|video| video.alpha);
    if let (Some(known), Ok(mut map)) = (stamp, cache.lock()) {
        map.insert(path.to_owned(), (known, alpha));
    }
    alpha
}

/// The project's videos, every one, by id.
fn videos(session: &Session) -> Vec<(String, Video)> {
    session
        .project()
        .media
        .iter()
        .filter(|item| item.kind == MediaKind::Video && !item.placeholder)
        .filter_map(|item| {
            Some((
                item.id.clone(),
                Video {
                    path: item.path.clone(),
                    width: item.width?,
                    height: item.height?,
                    range: item.color_range.map(concat_export::engine_range),
                    hdr: item.color_space.is_hdr(),
                    alpha: alpha_of(&item.path),
                },
            ))
        })
        .collect()
}

/// Queues the scrub copy and the proxy of every video not in `seen`, then
/// adds it there. A copy already written is adopted at once; a proxy is
/// only written for a video larger than full HD.
pub(crate) fn see_to(session: &Session, seen: &mut HashSet<String>) {
    let project = Path::new(session.path());
    for (id, video) in videos(session) {
        if seen.insert(id) {
            // Neither copy keeps alpha: the frame read from them would
            // draw the clear parts opaque over the lanes below. Alpha
            // videos are read from the original for scrubbing and playback.
            if video.alpha {
                log::info!(
                    "{}: alpha video, reading the original (no proxy or scrub copy)",
                    video.path
                );
                continue;
            }
            // The proxy first: the lane runs in order, and the scrub copy
            // is then made from the proxy rather than from the file again.
            concat_host::proxy::ensure(
                project,
                &video.path,
                video.width,
                video.height,
                video.range,
                video.hdr,
            );
            concat_host::scrub::ensure(
                project,
                &video.path,
                video.width,
                video.height,
                video.range,
                video.hdr,
            );
        }
    }
}

/// How many of the project's videos have no copy queued or being written.
pub(crate) fn preparing(session: &Session) -> crate::session::Preparing {
    let all = videos(session);
    let needed: Vec<_> = all.iter().filter(|(_, video)| !video.alpha).collect();
    let waiting = needed
        .iter()
        .filter(|(_, video)| {
            concat_host::scrub::pending(&video.path) || concat_host::proxy::pending(&video.path)
        })
        .count();
    let total = u32::try_from(needed.len()).unwrap_or(u32::MAX);
    crate::session::Preparing {
        ready: total.saturating_sub(u32::try_from(waiting).unwrap_or(u32::MAX)),
        total,
    }
}

/// Removes the scrub copies and proxies of media no longer in the project,
/// or read as a range they no longer are: nothing else clears them.
pub(crate) fn sweep(session: &Session) {
    let project = Path::new(session.path());
    let opaque: Vec<_> = videos(session)
        .into_iter()
        .filter(|(_, video)| !video.alpha)
        .collect();
    let keep: HashSet<_> = opaque
        .iter()
        .filter_map(|(_, video)| concat_host::scrub::path_for(project, &video.path, video.range))
        .collect();
    let swept = concat_host::scrub::sweep(project, &keep);
    if swept > 0 {
        log::info!(
            "{swept} stale scrub copies swept from {}",
            project.display()
        );
    }
    let keep: HashSet<_> = opaque
        .iter()
        .filter_map(|(_, video)| {
            concat_host::proxy::path_for(project, &video.path, video.range, video.hdr)
        })
        .collect();
    let swept = concat_host::proxy::sweep(project, &keep);
    if swept > 0 {
        log::info!("{swept} stale proxies swept from {}", project.display());
    }
}
