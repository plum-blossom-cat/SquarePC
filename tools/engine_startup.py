"""What build_native.py changes in the engine so that it connects sooner on the PC.

Each entry: file under native/, the text there now, the text to put in its place.
A text that is no longer there stops the build: look at what upstream changed."""

CHANGES = [
    # Connecting needs no client token and the token no connection: both at once.
    ("vendor/librespot-connect/src/spirc.rs",
     """        let _ = session.spclient().client_token().await?;

        // Connect *after* all message listeners are registered
        session.connect(credentials, true).await?;
""",
     """        // Connect *after* all message listeners are registered
        let (connected, token) = tokio::join!(
            session.connect(credentials, true),
            session.spclient().client_token(),
        );
        connected?;
        let _ = token?;
"""),
    # The files of the audio cache are counted behind the start, not before it.
    ("vendor/librespot-core/src/cache.rs",
     """        let mut limiter = SizeLimiter::new(limit);

        Self::init_dir(&mut limiter, path);
        Self::prune_internal(|| limiter.pop())?;

        Ok(Self {
            limiter: Mutex::new(limiter),
        })
    }
""",
     """        let _ = path;
        Ok(Self {
            limiter: Mutex::new(SizeLimiter::new(limit)),
        })
    }

    /// Counts what is already on disk, and prunes it. Called on a thread of its
    /// own: what is added or used meanwhile is newer, and is left as it is.
    fn fill(&self, path: &Path, limit: u64) {
        let mut found = SizeLimiter::new(limit);
        Self::init_dir(&mut found, path);
        {
            let mut limiter = self.limiter.lock().expect(CACHE_LIMITER_POISON_MSG);
            let SizeLimiter { queue, sizes, .. } = found;
            for (file, Reverse(accessed)) in queue.into_iter() {
                if limiter.sizes.contains_key(&file) {
                    continue;
                }
                let size = sizes.get(&file).copied().unwrap_or(0);
                limiter.add(&file, size, accessed);
            }
        }
        if let Err(e) = self.prune() {
            warn!("Could not prune the cache: {e}");
        }
    }
"""),
    ("vendor/librespot-core/src/cache.rs",
     """                size_limiter = Some(Arc::new(limiter));
""",
     """                let limiter = Arc::new(limiter);
                let (filled, dir) = (limiter.clone(), location.as_ref().to_owned());
                std::thread::spawn(move || filled.fill(&dir, limit));
                size_limiter = Some(limiter);
"""),
    ("src/engine.rs",
     """    sweep_stale_downloads(&recipe.cache_dir);
""",
     """    let swept = recipe.cache_dir.clone();
    std::thread::spawn(move || sweep_stale_downloads(&swept));
"""),
    # The servers Spotify last named, used at once and asked for again behind it.
    # Used once per session: if they fail, the next question goes to Spotify.
    ("vendor/librespot-core/src/apresolve.rs",
     """    spclient: VecDeque<SocketAddress>,
}
""",
     """    spclient: VecDeque<SocketAddress>,
    remembered: bool,
}

/// Longer ago than this, what Spotify said is not relied on.
const REMEMBERED_FOR: std::time::Duration = std::time::Duration::from_secs(3 * 24 * 3600);
"""),
    ("vendor/librespot-core/src/apresolve.rs",
     """        let data: ApResolveData = serde_json::from_slice(body.as_ref())?;

        Ok(data)
    }

    async fn apresolve(&self) {
        let result = self.try_apresolve().await;
""",
     """        let data: ApResolveData = serde_json::from_slice(body.as_ref())?;
        if !data.accesspoint.is_empty() && !data.dealer.is_empty() && !data.spclient.is_empty() {
            let _ = std::fs::write(self.remembered_file(), &body);
        }

        Ok(data)
    }

    fn remembered_file(&self) -> std::path::PathBuf {
        self.session().config().tmp_dir.join("access-points.json")
    }

    fn remembered(&self) -> Option<ApResolveData> {
        if self.lock(|inner| std::mem::replace(&mut inner.data.remembered, true)) {
            return None;
        }
        let file = self.remembered_file();
        let written = std::fs::metadata(&file).ok()?.modified().ok()?;
        if written.elapsed().ok()? > REMEMBERED_FOR {
            return None;
        }
        serde_json::from_slice(&std::fs::read(&file).ok()?).ok()
    }

    async fn apresolve(&self) {
        let result = match self.remembered() {
            Some(data) => {
                let session = self.session();
                tokio::spawn(async move {
                    let _ = session.apresolver().try_apresolve().await;
                });
                Ok(data)
            }
            None => self.try_apresolve().await,
        };
"""),
    ("vendor/librespot-core/src/apresolve.rs",
     """            spclient: self.process_ap_strings(resolve.spclient),
        }
    }

    pub async fn try_apresolve""",
     """            spclient: self.process_ap_strings(resolve.spclient),
            remembered: true,
        }
    }

    pub async fn try_apresolve"""),
]
