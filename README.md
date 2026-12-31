# Nylocas Clan Events

Nylocas Clan Events is a RuneLite plugin for [nylocas.com](https://nylocas.com) clan events. It shows your team's board in a side panel, can take a screenshot when you get a drop that counts, and can tell you in chat what is happening in the event.

Your in-game name has to be on a team for you to connect successfully. Everyone on the event uses the same key. The organizer copies that key from the Teams page on the website (it is labeled **Plugin key**) and shares it with the players. If the organizer resets the key, the old one stops working and open plugin sockets close.

## What you can do

- See a team's board, that team's place, and what each tile still needs. The team name at the top of the panel is a dropdown, so you can switch boards.
- Get a screenshot when a drop matches an open tile, save it on your computer, and send it in as proof.
- Post that same screenshot to the event's Discord channel, if the organizer set one up.
- Show the event code and the current UTC time on the game screen, so a proof image has both in it.
- Get a chat message for your own drops, teammate drops, approvals, rejections, and first-place changes.

## The board

![The side panel, with the board and a tile selected](https://i.imgur.com/A0NXRDS.png)

The top of the panel shows a team dropdown. It starts on your team. Under that, that team's place sits on the left and that team's points over the board maximum sit on the right. Drops and proofs still use your own team.

Tiles your team have finished are green. Tiles that are partially completed are yellow. Click the tiles to see the items, how many are approved, and where they are allowed from (hover on the items). The hover also lists who got each approved drop, in green, and who submitted each pending drop, in yellow. A yellow **pending** count is a proof the organizer has not reviewed yet.

## Settings

Settings are grouped into five sections. Everything is off by default.

![Plugin settings](https://i.imgur.com/CQvhubs.png)

### Sidebar

| Setting                 | What it does                                                                                          |
| ----------------------- | ----------------------------------------------------------------------------------------------------- |
| **Hide sidebar button** | Hides the sidebar button. The plugin can still connect, show chat messages, and submit proofs.        |

### Event

![Event settings](https://i.imgur.com/VP21GVQ.png)

| Setting                                 | What it does                                                                                                                                                                                                                                                                                                               |
| --------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Connect to nylocas.com**              | Lets the plugin load the event from the nylocas.com backend. RuneLite warns that this sends your IP address to a third-party server. Any request on the internet does that. The backend temporarily retains your IP address in memory for rate-limiting purposes only. IP addresses are not logged or stored persistently. |
| **Auto-connect upon login**             | Connects automatically when you log in.                                                                                                                                                                                                                                                                                   |
| **Key**                                 | The event key. Acts as the "Authentication" for the event you are in.                                                                                                                                                                                                                                                      |

### Submissions

A matching drop is one that the loaded board still needs and that can come from the tile's allowed sources.

It is recommended to take your own screenshot as a backup, unless you're confident that the automatic submission contains everything the organizer needs for approval. Automatic submissions can fail, and even successful submissions may be rejected by the organizer for various reasons.

![Submission settings](https://i.imgur.com/zHCyBEl.png)

| Setting                          | What it does                                                                                                                                                                                                                                                              |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Auto submit**                  | Sends a screenshot of the game as proof while the event is running. A matching drop before the start, or after the end, is not uploaded. The organizer approves or rejects it on the website.                                                                             |
| **Save locally**                 | Saves that screenshot on your computer while the event is running, in a folder named after the event. A matching drop before the start, or after the end, is not saved. This stays on your machine.                                                                       |
| **Send drop to Discord**         | When you get a drop while the event is running, it takes a screenshot of the game and sends it to the Discord webhook that the organizer has set. A matching drop before the start, or after the end, is not sent.                                                        |
| **Hide private messages**        | Hides private chat in the screenshot. This does nothing if Split private chat is off in the game's chat settings, unless this plugin's **Open game chat automatically** setting is also on.                                                                               |
| **Open game chat automatically** | Opens the game chat for the screenshot. Turn this on if you play with the chat box closed, or the proof is taken with the chat still hidden.                                                                                                                              |

The screenshot can show your username, the chat, and other players who are on screen.

### Overlay

The overlay sits at the top of the game. Before you connect, it shows the UTC time. After the event is loaded and before it starts, it counts down and hides the UTC time. Once the event is running it shows the event code and the time in UTC, in the form `5 Jan 2026 03:04 UTC`.

![The event code and UTC time on the game screen](https://i.imgur.com/UODboex.png)

![Overlay settings](https://i.imgur.com/z6UO8n9.png)

| Setting             | What it does                                              |
| ------------------- | --------------------------------------------------------- |
| **Display overlay** | Shows the overlay.                                        |
| **Code color**      | Color of the code, and of the countdown before the start. |
| **Time color**      | Color of the UTC time.                                    |

### Notifications

These are game-chat messages. Team names, the drop, the tile, and a rejection reason use the colors at the bottom of this section. The rest of the line stays the normal chat color.

Your own drop is announced once the event has started and the board is loaded. With **Auto submit** off, that line appears as soon as you receive the drop. With **Auto submit** on, it waits for the server. An accepted proof says `You got: …, auto submitted`. A failed one is the plain `You got: …` line, then a red failure line. The other notices arrive while the session is connected. The checkboxes only decide whether those lines are written in chat.

![Notification settings](https://i.imgur.com/z2WZO4g.png)

| Setting                   | What it does                                                                                              |
| ------------------------- | --------------------------------------------------------------------------------------------------------- |
| **First place changes**   | A team takes the lead, first place becomes a tie, or a team wins.                                         |
| **Own team drops**        | You or a teammate receive a drop for an event tile. If yours was sent in automatically, the line says so. |
| **Own team approvals**    | One of your team's proofs is approved. If that finishes the tile, the message says so.                    |
| **Own team rejections**   | One of your team's proofs is rejected or deleted. A rejection can include the organizer's reason.         |
| **Enemy team drops**      | Another team receives a drop for an event tile.                                                           |
| **Enemy team approvals**  | Another team's proof is approved.                                                                         |
| **Enemy team rejections** | Another team's proof is rejected or deleted.                                                              |
| **Drop color**            | Color of the item name.                                                                                   |
| **Tile color**            | Color of the tile name.                                                                                   |
| **Rejection color**       | Color of the rejection reason.                                                                            |
| **Own team color**        | Color of your team, and of the leader when your team is in front.                                         |
| **Enemy team color**      | Color of another team, and of the leader when another team is in front.                                   |

![A drop notice in game chat](https://i.imgur.com/gol9eCF.png)
