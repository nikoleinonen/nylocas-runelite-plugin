# Nylocas Clan Events

Nylocas Clan Events is a RuneLite plugin for [nylocas.com](https://nylocas.com) clan events. It shows your team's board in a side panel, can take a screenshot when you get a drop that counts, and can tell you in chat what is happening in the event.

Your in-game name has to be on a team for you to connect successfully. Everyone on the event uses the same key. The organizer copies that key from the Teams page on the website (it is labeled **Plugin key**) and shares it with the players. If the organizer resets the key, the old one stops working and open plugin sockets close.

## What you can do

- See a team's board, that team's place, and what each tile still needs. The team name at the top of the panel is a dropdown, so you can switch boards. The open list shows each team's place and points.
- Get a screenshot when a drop matches an open tile, save it on your computer, and send it in as proof.
- With **Auto submit** on, post that same screenshot to the event's Discord channel, if the organizer set one up.
- Show the event code and the current UTC time on the game screen during the event, so a proof image has both in it.
- Get a chat message for your own drops, teammate drops, approvals, rejections, and first-place changes.

## The board

![The side panel, with the board and a tile selected](https://i.imgur.com/A0NXRDS.png)

The top of the panel shows a team dropdown. It starts on your team. The closed dropdown shows that team name. Open the list to see each team's place on the left and that team's points over the board maximum on the right. Tied teams show that place as `Tied 1st`, `Tied 2nd`, and so on. The open list grows wider than the panel when a team name needs the extra space. Your team stays at the top of the list, and the other teams keep event order. Under the dropdown, that team's place sits on the left and that team's points over the board maximum sit on the right. Drops and proofs still use your own team.

Before the event starts, the panel counts down above the session buttons, in the form `Starts in: 10d 10h 18m 22s`. During the event, that same spot counts down with `Ends in: 10d 10h 18m 22s`.

Tiles your team have finished are green. Tiles that are partially completed are yellow. Click a tile to see its name and point value, the items, and how many are approved. Free tiles show the name only. Hover an item to see the sources it is allowed from, who got each approved drop, and who submitted each pending drop. Repeat drops from the same player are grouped. A yellow **pending** count is a proof the organizer has not reviewed yet.

While the board is hidden, each cell shows `?` and the panel counts down to the reveal, in the form `Board revealed in:` then `10d 10h 18m 22s`.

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
| **Key**                                 | The event key. Acts as the "Authentication" for the event you are in. The plugin clears this field when it learns the event has ended.                                                                                                                                                    |

### Submissions

A matching drop is one that the loaded board still needs and that can come from the tile's allowed sources.

It is recommended to take your own screenshot as a backup, unless you're confident that the automatic submission contains everything the organizer needs for approval. Automatic submissions can fail, and even successful submissions may be rejected by the organizer for various reasons.

![Submission settings](https://i.imgur.com/zHCyBEl.png)

| Setting                          | What it does                                                                                                                                                                                                                                                              |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Auto submit**                  | Sends a screenshot of the game as proof while the event is running. A matching drop before the start, or after the end, is not uploaded. The organizer approves or rejects it on the website. If the organizer has set a Discord webhook, the same screenshot is also sent there. RuneLite warns that this sends your IP address to Discord. |
| **Save locally**                 | Saves that screenshot on your computer while the event is running, in a folder named after the event. A matching drop before the start, or after the end, is not saved. This stays on your machine.                                                                       |

The plugin opens game chat and hides private messages for the screenshot.

### Overlay

The overlay sits at the top of the game. It is shown only while you are connected and the client has received the event code. It shows the event code and the time in UTC, in the form `5 Jan 2026 03:04 UTC`. It stays hidden before the event starts and after the event ends.

![The event code and UTC time on the game screen](https://i.imgur.com/UODboex.png)

![Overlay settings](https://i.imgur.com/z6UO8n9.png)

| Setting             | What it does                                              |
| ------------------- | --------------------------------------------------------- |
| **Display overlay** | Shows the overlay after the event code is received. |
| **Code color**      | Color of the event code.                            |
| **Time color**      | Color of the UTC time.                              |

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
