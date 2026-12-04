sub init()
    m.top.functionName = "fetchWallpapers"
end sub

sub fetchWallpapers()
    url = "https://raw.githubusercontent.com/KetanDutt/SpotlightStudio/refs/heads/main/data/wallpapers.json"
    xfer = CreateObject("roUrlTransfer")
    xfer.SetCertificatesFile("common:/certs/ca-bundle.crt")
    xfer.InitClientCertificates()
    xfer.SetUrl(url)

    body = xfer.GetToString()
    if body = invalid or body = "" then
        m.top.urls = []
        return
    end if

    items = ParseJson(body)
    if type(items) <> "roArray" then
        m.top.urls = []
        return
    end if

    filtered = []
    for each item in items
        if item.source_url <> invalid and item.source_url <> ""
            if item.quality = "4K / UHD" or item.quality = "FHD (1080p)"
                filtered.push(item.source_url)
            end if
        end if
    end for

    m.top.urls = filtered
end sub
