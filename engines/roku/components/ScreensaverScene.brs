sub init()
    m.poster = m.top.findNode("wallpaperPoster")
    m.timer = m.top.findNode("rotateTimer")
    m.urls = []

    m.timer.observeField("fire", "onTimerFire")

    m.fetchTask = CreateObject("roSGNode", "FetchTask")
    m.fetchTask.observeField("urls", "onUrlsLoaded")
    m.fetchTask.control = "RUN"
end sub

sub onUrlsLoaded()
    m.urls = m.fetchTask.urls
    if m.urls.count() > 0
        showRandomWallpaper()
        m.timer.control = "start"
    end if
end sub

sub onTimerFire()
    showRandomWallpaper()
end sub

sub showRandomWallpaper()
    if m.urls.count() = 0 then return
    idx = Rnd(m.urls.count()) - 1
    m.poster.opacity = 0.0
    m.poster.uri = m.urls[idx]
    m.poster.opacity = 1.0
end sub
