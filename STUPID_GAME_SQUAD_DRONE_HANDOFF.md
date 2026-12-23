Stupid Game --- Squad, Drone & Related Systems Handoff
Repository: dattastorejp-pixel/Stupid-game
Branch: main
Latest fix commit: c44b8f130baeb459e2b810bb94dc0e6810b7e8cc
Status: First bug-fix pass committed; build and regression tests not yet verified.
Instructions for AI Studio
Use this document as the current implementation handoff.
Pull or import the latest main branch before making changes.
Inspect the current Kotlin implementation before editing. The fixes listed below are already committed; do not reintroduce the old behavior.
Keep gameplay/system logic separate from the later visual-polish pass.
Do not replace the existing Android/Kotlin architecture or introduce APIs from Unity, Godot, or another engine.
Do not silently change balance decisions identified as open below. Implement only after checking the intended design.
Do not claim tests or builds passed unless they have actually been run and their results verified.
Do not check or modify GitHub Actions/workflows as part of this task.
1. Fixes already committed
Squad and drone combat
Drone attacks no longer receive hero-only damage multipliers and critical chance a second time when routed through the shared enemy-damage function.
Ghost Echo attacks also bypass hero-only damage modifiers.
Scavenge rewards are attributed centrally when a Scavenge-owned attack kills an enemy. The intended attribution includes direct kills and secondary kills caused by projectile splash/area or chain damage.
Support AI healing is restricted to the active squad rather than healing benched drones.
Medic healing receives a bonus when the Medic is assigned the Support directive.
Reboot Pulse cooldown decreases even when no run is active.
Drone progression
Scout evolution is routed through an upgrade-preserving helper.
Evolution reapplies the Scout's level-based attack upgrades to the selected evolved base stats rather than discarding purchased levels.
The evolution helper prevents evolving the same Scout more than once.
Cards and fusion
Card fusion adds the full quantity from the consumed card stack to the retained stack.
The Fused name prefix is only applied once when the fusion threshold is reached.
Saving and persistence
Immediate saves were added after: - Successful Reboot Pulse activation. - Ghost Echo creation. - Successful card fusion. - God Mode toggles.
Squad descriptions
AI directive descriptions were adjusted to better match implemented behavior.
Passive-tree descriptions were adjusted where effects apply more broadly than Gunner alone.
Regression tests added
Tests were added for: - Companion damage ignoring hero-only multipliers and critical chance. - Scavenge reward attribution for secondary projectile area kills. - Scout evolution preserving purchased attack upgrades. - Reboot cooldown progression outside an active run. - Support AI not healing benched companions. - Card fusion preserving stack quantities and avoiding repeated fused-name prefixes.
Verification caveat: These tests were committed but were not run during the fix pass. No successful Android build is being claimed.
2. Remaining implementation work
Priority A --- Squad AI and role behavior
A1. Aggressive directive
Current description/behavior should not promise forward pursuit unless forward pursuit is implemented.
Decide whether Aggressive should make drones move toward threats or simply improve target selection/attack behavior.
Implement the chosen behavior consistently across compatible drone roles.
Update UI descriptions to match actual behavior.
A2. Defensive directive
Current defensive behavior heals the drone itself and the hero; it does not provide the advertised squad-wide healing.
Decide whether Defensive should heal:
the drone itself,
the hero,
nearby active drones,
or a combination.
Implement the chosen behavior and update the description.
Do not accidentally heal benched drones unless that is explicitly intended.
A3. Medic directive handling
Medic has dedicated healing behavior. Ensure all AI directives have a clear and meaningful effect on Medic behavior.
Avoid making the generic AI handler and Medic-specific handler conflict or apply duplicate bonuses.
A4. Tank/Bulwark behavior
Current Bulwark shielding primarily protects the Bulwark itself.
Decide whether its intended role includes protecting nearby active allies.
If squad protection is intended, implement ally damage reduction with clear duration, range, cooldown, and stacking rules.
Add visual feedback later during the dedicated visual pass; do not mix visual polish into the gameplay fix.
A5. Distinct drone roles
Review all seven drone types and ensure their gameplay roles are meaningfully differentiated.
Avoid leaving multiple roles with effectively identical attack behavior unless intentional.
Preserve the three-drone active deployment limit and existing formation/AI systems.
Priority B --- Drone progression and balance
B1. Scout speed stat
Scout has a stored speed stat, but no meaningful movement/targeting use was found in the audit.
Either implement a meaningful gameplay benefit or remove/replace the unused stat.
Do not add arbitrary movement behavior without checking the existing formation and combat architecture.
B2. Ghost Echo limits
Ghost Echo creation currently has no apparent capacity, resource cost, or cooldown.
This is a balance/design decision, not automatically a bug.
Decide whether unlimited free creation is intended.
If not intended, specify and implement a cap, cost, cooldown, or combination.
Preserve existing save compatibility.
B3. Drone passive tree
Review modifier scope and descriptions across all branches.
Confirm each passive affects the intended drone roles and attack types.
Check upgrade/refund behavior for stat drift.
Add regression tests for any corrected modifier calculations.
B4. Evolution balance
Scout upgrade preservation has been addressed.
Review evolution behavior and stat preservation for all other evolvable drone types, if applicable.
Ensure evolution does not silently erase upgrades, bond, equipment, or other persistent progression.
Priority C --- Other Squad-related systems
C1. Tamed pilots
Tamed pilots are recorded/displayed but were not found integrated into the deployable companion roster.
Determine whether they are intended to be deployable squad members or a separate collection/progression feature.
If deployable, define their compatibility with the active roster limit, formations, AI directives, and persistence.
C2. Enemy cards
Enemy cards can be collected and fused.
Their fused effects did not appear to have a clear combat or progression integration in the audited code.
Decide whether cards are collection-only or should provide gameplay effects.
Do not invent card bonuses without a design decision.
C3. Card fusion UI
Show the quantity of each card stack in the collection and fusion selection.
Preview the resulting stack quantity and fused state before confirming.
Keep the existing rule requiring two distinct card entries unless the design is deliberately changed.
Ensure fusion results persist correctly.
Priority D --- Save compatibility and reliability
D1. God Mode migration
New default state disables God Mode.
Older saves that explicitly store godmode: true may continue loading with it enabled.
Decide whether old saves should retain the player's setting or be migrated to disabled.
Do not overwrite or reset player saves without an explicit migration rule.
D2. Reboot Pulse activation
Cooldown now progresses outside combat.
Decide whether Reboot Pulse should be activatable outside an active run.
If not, reject activation safely and provide clear UI feedback.
If it is allowed, ensure the effect has a sensible outcome outside combat.
D3. Save/load review
Verify that all Squad actions which mutate persistent state save at the correct time.
Check save/load behavior for roster, active formation, AI directives, drone HP/downed state, upgrades, bond, Ghost Echoes, cards, fusion state, and cooldowns.
Avoid unnecessary writes every frame; use event/action-based saves where appropriate.
3. Later visual pass --- do not mix into the current gameplay task
The project owner intends to do one consolidated visual pass in AI Studio after gameplay/system work is stable.
Keep these items for that later pass: - Create/finish proper sprites for all seven drones. - Replace remaining placeholder drone drawings. - Improve drone attack, damage, shield, downed, and recovery animations. - Improve squad UI and passive-tree presentation. - Add clearer combat feedback and ability effects. - Review overall UI/UX consistency.
Do not repeatedly polish individual screens during the current systems work. Preserve the existing hero sprite sheet and current art direction.
4. Required verification checklist
Run these checks after implementation and report the actual results:
[ ]
Run the Android/Kotlin unit test suite, including the newly added regression tests.
[ ]
Build the Android project.
[ ]
Recruit, upgrade, repair, and deploy drones.
[ ]
Verify the three-drone active limit.
[ ]
Test all four AI directives across all seven drone roles.
[ ]
Verify Medic healing and Defensive behavior.
[ ]
Verify Bulwark shield behavior and ally protection if implemented.
[ ]
Verify drone damage is not multiplied by hero-only modifiers a second time.
[ ]
Verify Scavenge rewards for direct, splash, area, and chain kills.
[ ]
Verify Scout evolution preserves purchased upgrades.
[ ]
Verify Reboot Pulse activation and cooldown in and outside combat.
[ ]
Verify Ghost Echo behavior and any newly agreed limit/cost.
[ ]
Fuse card stacks with quantities greater than one and verify the resulting count.
[ ]
Save, close/relaunch, and verify Squad/card state persists.
[ ]
Load an older save and check God Mode compatibility/migration.
[ ]
Report any untested items explicitly; do not infer success from code inspection.
5. Recommended implementation order
Complete role-specific AI behavior and correct any remaining description mismatches.
Resolve Bulwark ally protection and distinct drone role behavior.
Decide and implement Scout speed and Ghost Echo balance.
Review the drone passive tree and evolution progression.
Decide the intended gameplay role of tamed pilots and enemy cards.
Review save compatibility and persistence.
Run regression tests and build verification.
Once gameplay is stable, perform the single consolidated visual/UI pass.
6. Scope and change-control notes
Repository: dattastorejp-pixel/Stupid-game
Work directly on main, after pulling the latest changes.
Latest known fix commit: c44b8f1.
Inspect the latest main before editing because additional commits may have been pushed since this handoff was written.
Do not revert the committed fixes listed in Section 1.
Keep changes focused on the systems described here.
Do not modify unrelated systems or generated build/cache files.
Do not claim a test, build, or runtime check succeeded unless it was actually executed and verified.
