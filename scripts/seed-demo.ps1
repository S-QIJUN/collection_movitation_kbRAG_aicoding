param(
    [string]$BaseUrl = 'http://127.0.0.1:8080',
    [switch]$Force
)

$ErrorActionPreference = 'Stop'

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [hashtable]$Body
    )

    $json = $Body | ConvertTo-Json -Depth 8 -Compress
    $bytes = [Text.Encoding]::UTF8.GetBytes($json)
    return Invoke-RestMethod `
        -Method $Method `
        -Uri "$BaseUrl$Path" `
        -ContentType 'application/json; charset=utf-8' `
        -Body $bytes
}

$tree = Invoke-RestMethod -Uri "$BaseUrl/api/tree"
if ($tree.stats.leafCount -gt 0 -and -not $Force) {
    throw "当前收藏库不是空的。演示数据不会重复写入；如确实要追加，请加 -Force。"
}

$demo = @(
    @{
        purpose = '拍照技巧'
        entries = @(
            @{
                title = '手机夜景人像怎么拍'
                description = '从打光、参数到后期，适合旅行时快速上手。'
                platform = 'B站'
                url = 'https://example.com/demo/night-portrait'
                whySaved = '旅行夜拍人像时，按视频里的打光和参数设置'
            },
            @{
                title = 'Lightroom 旅行调色预设'
                description = '一组偏暖的旅行照片调色参数，含手机版导入方法。'
                platform = '小红书'
                url = 'https://example.com/demo/lightroom-preset'
                whySaved = '旅行照片发朋友圈前，快速统一成暖色调'
            }
        )
    },
    @{
        purpose = '面试准备'
        entries = @(
            @{
                title = 'JVM 内存模型 10 分钟速记'
                description = '用一张图讲清堆、栈、方法区和程序计数器。'
                platform = 'B站'
                url = 'https://example.com/demo/jvm-memory'
                whySaved = '面试被问内存分区时，快速回忆堆、栈和方法区'
            },
            @{
                title = '系统设计：短链接服务'
                description = '从哈希、发号器到缓存和分库分表的完整拆解。'
                platform = '个人博客'
                url = 'https://example.com/demo/system-design'
                whySaved = '准备系统设计轮时，照着拆解高并发和存储方案'
            },
            @{
                title = '旧版 JVM 面试题库（2023）'
                description = '已停更的旧题库，链接可能已经失效。'
                platform = '知乎'
                url = 'https://example.com/demo/old-jvm-questions'
                whySaved = '曾经想补 JVM 基础，后来换成更新的版本'
                invalid = $true
            }
        )
    },
    @{
        purpose = '装修避坑'
        entries = @(
            @{
                title = '小户型灯光布局清单'
                description = '按空间列出主灯、氛围灯和阅读灯的位置。'
                platform = '小红书'
                url = 'https://example.com/demo/lighting-layout'
                whySaved = '装修定灯位前，对照清单避免客厅过暗'
            },
            @{
                title = '全屋插座高度图'
                description = '一张按区域标注插座高度的施工参考图。'
                platform = '抖音'
                url = 'https://example.com/demo/socket-height'
                whySaved = '水电交底时，拿这张图逐个核对插座高度'
            }
        )
    }
)

foreach ($group in $demo) {
    $purpose = Invoke-Api -Method POST -Path '/api/purpose' -Body @{ name = $group.purpose }
    foreach ($entry in $group.entries) {
        $leaf = Invoke-Api -Method POST -Path '/api/entry' -Body @{
            parentId = $purpose.id
            title = $entry.title
            description = $entry.description
            platform = $entry.platform
            url = $entry.url
            whySaved = $entry.whySaved
        }
        if ($entry.invalid) {
            Invoke-Api -Method PATCH -Path "/api/entry/$($leaf.entry.id)/status" -Body @{ status = 'invalid' } | Out-Null
        }
    }
    Write-Host "seeded purpose: $($group.purpose)"
}

$result = Invoke-RestMethod -Uri "$BaseUrl/api/tree"
Write-Host "done: $($result.stats.purposeCount) purposes, $($result.stats.activeCount) active, $($result.stats.invalidCount) invalid"
