package app.frame.video.data.remote.newpipe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameInnerTubeShortsTest {
    @Test
    fun parsesShortsShelfAndContinuation() {
        val body = """
            {
              "contents": {
                "twoColumnSearchResultsRenderer": {
                  "primaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "itemSectionRenderer": {
                            "contents": [
                              {
                                "gridShelfViewModel": {
                                  "contents": [
                                    {
                                      "shortsLockupViewModel": {
                                        "entityId": "shorts-shelf-item-dQw4w9WgXcQ",
                                        "onTap": {
                                          "innertubeCommand": {
                                            "reelWatchEndpoint": { "videoId": "dQw4w9WgXcQ" }
                                          }
                                        },
                                        "overlayMetadata": {
                                          "primaryText": { "content": "First Short" }
                                        },
                                        "thumbnailViewModel": {
                                          "thumbnailViewModel": {
                                            "image": {
                                              "sources": [
                                                { "url": "https://i.ytimg.com/vi/dQw4w9WgXcQ/small.jpg", "width": 405, "height": 720 },
                                                { "url": "https://i.ytimg.com/vi/dQw4w9WgXcQ/large.jpg", "width": 1080, "height": 1920 }
                                              ]
                                            }
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "shortsLockupViewModel": {
                                        "entityId": "shorts-shelf-item-9bZkp7q19f0",
                                        "accessibilityText": "Fallback title, 12M views - play Short",
                                        "overlayMetadata": {}
                                      }
                                    },
                                    {
                                      "shortsLockupViewModel": {
                                        "entityId": "shorts-shelf-item-dQw4w9WgXcQ",
                                        "overlayMetadata": {
                                          "primaryText": { "content": "Duplicate Short" }
                                        }
                                      }
                                    },
                                    {
                                      "shortsLockupViewModel": {
                                        "entityId": "shorts-shelf-item-invalid"
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        },
                        {
                          "continuationItemRenderer": {
                            "continuationEndpoint": {
                              "continuationCommand": { "token": "first-token" }
                            }
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val page = FrameInnerTubeShorts.parse(body)

        assertEquals(listOf("dQw4w9WgXcQ", "9bZkp7q19f0"), page.items.map { it.videoId })
        assertEquals("First Short", page.items[0].title)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/large.jpg", page.items[0].thumbnailUrl)
        assertTrue(page.items[0].isShortFormContent)
        assertEquals("Fallback title", page.items[1].title)
        assertEquals("https://i.ytimg.com/vi/9bZkp7q19f0/hqdefault.jpg", page.items[1].thumbnailUrl)
        assertEquals("first-token", page.nextToken)
    }

    @Test
    fun readsContinuationPageTokenAndItems() {
        val body = """
            {
              "onResponseReceivedCommands": [
                {
                  "appendContinuationItemsAction": {
                    "continuationItems": [
                      {
                        "itemSectionRenderer": {
                          "contents": [
                            {
                              "shortsLockupViewModel": {
                                "onTap": { "innertubeCommand": { "reelWatchEndpoint": { "videoId": "kJQP7kiw5Fk" } } },
                                "overlayMetadata": { "primaryText": { "content": "Second Page Short" } }
                              }
                            }
                          ]
                        }
                      },
                      {
                        "continuationItemRenderer": {
                          "button": {
                            "buttonRenderer": {
                              "command": {
                                "continuationCommand": { "token": "next-token" }
                              }
                            }
                          }
                        }
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val page = FrameInnerTubeShorts.parse(body)

        assertEquals(listOf("kJQP7kiw5Fk"), page.items.map { it.videoId })
        assertEquals("Second Page Short", page.items.single().title)
        assertEquals("next-token", page.nextToken)
    }

    @Test
    fun handlesResponseWithoutShortsOrContinuation() {
        val page = FrameInnerTubeShorts.parse("""{"contents":{}}""")

        assertTrue(page.items.isEmpty())
        assertNull(page.nextToken)
    }
}
