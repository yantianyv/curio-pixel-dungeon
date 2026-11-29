/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.curios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PendingCurioChoice;

import java.util.ArrayList;

//奇物获取流程的统一入口，各来源挂钩点只调用这里：
//offer(tier)      固定阶数来源（BOSS/任务/负面），默认 3 选 1
//offer(n, tier)   固定阶数、自定义候选数
//offer(n, weights) 阶数权重来源（兑换券）
//offer(curio)     固定发放指定奇物（N=1 的特例）
public class CurioChoice {

	public static void offer(int tier){
		offer(3, tier);
	}

	public static void offer(int n, int tier){
		begin(CurioRegistry.rollCandidates(n, tier));
	}

	public static void offer(int n, float[] tierWeights){
		begin(CurioRegistry.rollCandidates(n, tierWeights));
	}

	public static void offer(Curio fixed){
		ArrayList<Curio> options = new ArrayList<>();
		options.add(fixed);
		begin(options);
	}

	private static void begin(ArrayList<Curio> options){
		//候选池耗尽（全部已持有）：该来源视为无奖励，不弹窗
		if (options == null || options.isEmpty()) return;
		if (Dungeon.hero == null) return;
		Buff.append(Dungeon.hero, PendingCurioChoice.class).setup(options);
	}
}
