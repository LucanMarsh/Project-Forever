package com.projectforever;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandPermissionLevels;

/** {@code /days} shows progress to anyone; {@code /days set <days>} lets an operator correct it. */
public final class DaysCommand {
	private static final int MAX_DAYS = 1_000_000;

	private DaysCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("days")
			.executes(context -> show(context.getSource()))
			.then(Commands.literal("set")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("days", IntegerArgument.integer(0, MAX_DAYS))
					.executes(context -> set(context.getSource(), IntegerArgument.getInteger(context, "days"))))));
	}

	private static int show(CommandSourceStack source) {
		Milestones milestones = DayTracker.currentMilestones();
		if (milestones == null) {
			return 0;
		}

		Stage next = milestones.nextStage();
		String goal = next == null ? "All armour is unlocked." : next.title + " armour unlocks in " + milestones.daysUntil(next) + " day(s).";
		String paused = milestones.isCounting()
			? ""
			: " Paused: " + milestones.playersOnline() + " of " + milestones.playersRequired() + " players online.";
		source.sendSuccess(() -> Component.literal("Days together: " + milestones.daysTogether() + ". " + goal + paused), false);
		return (int) milestones.daysTogether();
	}

	private static int set(CommandSourceStack source, int days) {
		DayTracker tracker = DayTracker.current();
		if (tracker == null) {
			return 0;
		}

		tracker.setDaysTogether(days);
		source.sendSuccess(() -> Component.literal("Days together set to " + days), true);
		return days;
	}
}
