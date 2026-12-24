# RerollPlus

![action](https://boxadactle.dev/img/rerollplus/rerolling.png)

**RerollPlus** is a client-side Minecraft mod for Fabric and NeoForge that finds the novice villager trade you want. Pick a villager, a workstation, and an offer. The mod breaks and replaces the workstation, checks each new set of trades, and stops at the first match. It leaves the workstation in place so you can inspect the offer and make the trade yourself.

For example, choose **Mending I for up to 30 emeralds and one book**. A cheaper book with a different enchantment is a miss. Mending I for 31 emeralds is also a miss. Mending I for 30 or fewer emeralds and a book ends the run. You can switch to another application while you wait.

> [!WARNING]
> Many multiplayer servers prohibit the use of macros. RerollPlus is, by definition, a macro. Always check your server's rules before using this mod. Use it at your own risk.

## Installation and compatibility

This version targets **Minecraft Java Edition 26.4.1**. Install the jars for your loader in your Minecraft instance’s `mods` folder, then launch the game with that loader.

| Client loader | Install | In-game settings |
| --- | --- | --- |
| Fabric | RerollPlus for Fabric, BoxLib 24.x for Fabric, and Fabric API | Open RerollPlus in Mod Menu and select its configuration button. Mod Menu is optional. |
| NeoForge | RerollPlus for NeoForge and BoxLib 24.x for NeoForge | Open RerollPlus in the **Mods** screen and select its configuration button. |

RerollPlus works in singleplayer and on a dedicated vanilla server with the mod installed only on the client. [BoxLib](https://modrinth.com/mod/boxlib) · [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) · [Mod Menu](https://modrinth.com/mod/modmenu)

## Set up your first reroll

### 1. Prepare the villager

Find an adult, unemployed villager that can take a job. If it already has a profession and you have never traded with it, break its workstation and wait for it to lose the job. Bring the workstation for your desired profession. For a librarian, bring a lectern and, for faster rerolls, an axe. 

![Prepare the villager](https://boxadactle.dev/img/rerollplus/villager.png)

### 2. Select the villager.

Stand where you can see and reach both the villager and the planned workstation. Run `/rerollplus`, click **Select from World...** beside **Villager**, aim at the villager, and left-click. A cyan outline marks the target.

![Run the command](https://boxadactle.dev/img/rerollplus/command.png)

### 3. Mark the workstation space. 

Click **Select from World...** beside **Workbench Location**. Aim at the face of the block that will support the workstation. Left-click when the yellow-green outline encloses the empty space where you want the workstation to go.

![Select the workbench](https://boxadactle.dev/img/rerollplus/workbench.png)

### 4. Choose the profession.

Under **Desired Profession**, pick a profession by its name and workstation icon, then click **Done**. The setup screen tells you whether you have its workstation. 

![Choose profession](https://boxadactle.dev/img/rerollplus/profession.png)

### 5. Select your desired trade.

Open **Select Trade**, pick a novice offer, and click **Set requirements…**. The macro will reroll the trades in this villager until this trade has been found.

![Choose trade](https://boxadactle.dev/img/rerollplus/trading.png)

### 6. Save and start. 

For a librarian’s enchanted book, search for `Mending`, select the result, set **Maximum price** to 30, and click **Save trade**. Back on the setup screen, click **Start rerolling**.

![selecting trade](https://boxadactle.dev/img/rerollplus/mending.png)

### 7. Do it again

Reopen `/rerollplus` to reuse or edit the setup during the same game session. Changing profession clears the previous trade. **Cancel** on the main setup screen clears the entire setup.

![Do it again](https://boxadactle.dev/img/rerollplus/setup.png)

## What counts as a match?

Each trade row shows both sides from **your** perspective. **Pay** is what you give the villager. **Receive** is what you get. This matters when two offers give the same result. For example, a farmer buying carrots and a farmer buying wheat both give emeralds, but only the selected crop matches.

| Requirement | How it works |
| --- | --- |
| Result | The result item and stack size must match. |
| Enchanted books | Select a specific enchantment and level. The search box filters the available rolls by name and accepts multiple search terms. |
| Equipment and dyes | For offers with randomized equipment, choose a listed enchantment combination or dye result. Choose **Any roll** if you only care about the item and price. This also works for enchanted books. |
| Primary payment | The trade determines the payment item. **Maximum price** is inclusive and uses the base price before player discounts. The slider follows the selected roll’s price range. A fixed-price offer displays its fixed cost. |
| Second payment | The second item and its count must match exactly. For a librarian’s enchanted book, the extra book is required even when the emerald price is below your cap. |

The selector lists level-one offers for the chosen profession. In singleplayer it reads the world’s trade definitions. In multiplayer it uses the bundled vanilla catalog, including **Villager Trade Rebalance** when the server enables that experiment. Regional offers are filtered by the selected villager’s type. A server’s custom trades can differ from the list, and the selector flags trade definitions it cannot describe. During the run, the macro checks the offers the server actually sends.

## Professions and workstations

These are the 13 vanilla professions. The examples below come from the standard novice trade pool. A villager rolls a selection from that pool each time it takes the job.

| Profession | Workstation | Example novice trade |
| --- | --- | --- |
| Armorer | Blast furnace | Buy iron boots |
| Butcher | Smoker | Sell raw chicken |
| Cartographer | Cartography table | Buy an empty map |
| Cleric | Brewing stand | Sell rotten flesh |
| Farmer | Composter | Sell carrots |
| Fisherman | Barrel | Buy a bucket of cod |
| Fletcher | Fletching table | Sell sticks |
| Leatherworker | Cauldron | Buy dyed leather pants |
| Librarian | Lectern | Buy an enchanted book |
| Mason | Stonecutter | Sell clay balls |
| Shepherd | Loom | Buy shears |
| Toolsmith | Smithing table | Buy a stone pickaxe |
| Weaponsmith | Grindstone | Buy an enchanted iron sword |

## What happens during a run?

- **Hotbar preparation.** The macro looks through your inventory and offhand for the workstation and the fastest suitable tool you carry, accounting for mining efficiency. It moves them into the hotbar as needed. A lectern can be broken by hand. If a workstation requires a particular tool to drop in Survival, the macro asks you to bring one.
- **Offer checking.** The macro places the workstation, waits for the villager to take the job, and interacts with it. The trading screen stays hidden while it checks every offer. On a miss, the macro closes the trade, equips the tool, and breaks the workstation.
- **Pickup and return.** In Survival, the macro waits briefly for automatic pickup. If the workstation lands farther away, it looks for the new drop, walks to collect it, and walks back to the starting spot. Once the villager has lost its job, the next placement begins. In Creative, keep a workstation in your inventory for replacement.
- **Match and handoff.** Chat displays **Matching offer found! The workstation is in place.** The macro restores your view and selected hotbar slot. The cursor stays free after the automatic stop. Return to the villager and complete a trade yourself to lock in its offers.

### Background use and Escape

The HUD reads **Rerolling trades · Esc to stop**. Your desktop cursor is free, so you can use another application. While the macro runs, Minecraft ignores mouse movement, clicks, scrolling, and gameplay keys, and keeps ticking when its window loses focus.

To stop early, focus Minecraft and press **Escape**. Control returns immediately, even during mining or pickup. If you cancel mid-cycle, check whether the workstation is still on the ground or in your inventory before restarting. Minecraft resumes its usual pause-on-focus-loss behavior when the run ends.

## Configuration

Use your loader’s configuration screen or edit `config/rerollplus.json` in your Minecraft instance. Both settings are in seconds.

| Setting | Default | Range | When to change it |
| --- | --- | --- | --- |
| `awaitInterval` | 15 | 10–60 | Give a slow villager more time to claim the workstation before another placement. This also sets how long to wait for offers to arrive or for the villager to lose its job. |
| `pickupWait` | 2 | 1–10 | Increase this to allow more time for automatic pickup. Decrease it to start walking toward a distant drop sooner. |

## Troubleshooting

| What you see | What to check |
| --- | --- |
| **Start rerolling** is unavailable or setup is rejected | Select the villager, location, profession, and trade, then click **Save trade**. Dismount, leave spectator mode, and put down any item held on the inventory cursor. |
| The villager keeps its job or sends no offers | Use an awake, untraded novice during working hours. Check for another workstation it could have claimed. A villager with trading experience keeps its trades. |
| The workstation cannot be placed or harvested | Check the highlighted space, the supporting block face, and your line of sight. Stand within reach of both the space and the villager, with the workstation and a suitable tool available. |
| The workstation cannot be recovered, or the player cannot walk back | Leave inventory space and a walkable route between the starting spot and the drop. The macro stops if pickup or the return walk times out. |
| A book looks affordable but the run continues | Check its enchantment, level, and base emerald price. A discount in the trading screen can bring the displayed price below your cap while the base price is still too high. |
| The run reports an interruption | Opening another in-game menu, changing worlds, mounting, or losing the selected villager can end the run. Read the chat message and reopen `/rerollplus` to check the setup. |

## Project and translations

For a bug report, include the Minecraft version, loader, profession, selected trade, and any chat message shown when the run stopped. [Issue tracker](https://github.com/Boxadactle/RerollPlus/issues)

The shared screens, macro, and language files live in `common`. The `fabric` and `neoforge` modules provide loader integration. To contribute a translation, use the English language file as a template and keep its keys and format placeholders. [English translations](common/src/main/resources/assets/rerollplus/lang/en_us.json) · [Changelog](CHANGELOG.md) · [License](LICENSE)
