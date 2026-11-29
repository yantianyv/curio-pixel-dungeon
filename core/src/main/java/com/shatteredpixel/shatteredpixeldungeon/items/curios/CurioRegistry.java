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
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

//奇物注册表：按阶数分组的权重表，负责候选生成。
//与官方 Generator 完全隔离，奇物不会进入任何官方物品池。
public class CurioRegistry {

	//tier(0~3) -> (奇物类 -> 相对权重)
	@SuppressWarnings("unchecked")
	private static final LinkedHashMap<Class<? extends Curio>, Float>[] tiers = new LinkedHashMap[4];

	static {
		for (int i = 0; i < tiers.length; i++) tiers[i] = new LinkedHashMap<>();

		//临时注册，正式奇物实装后移除
		register(TestCurio.class, 1, 1);
	}

	public static void register(Class<? extends Curio> curio, int tier, float weight){
		tiers[tier].put(curio, weight);
	}

	private static boolean isHeld(Class<? extends Curio> curio){
		return Dungeon.hero != null && Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.getItem(curio) != null;
	}

	//从指定阶数中 roll 一个候选；排除已持有的与本次已入选的；池空时向低一阶补充（0 阶除外）
	private static Class<? extends Curio> rollTier(int tier, ArrayList<Class<? extends Curio>> excluded){
		for (int t = tier; t >= 0; t--){
			ArrayList<Class<? extends Curio>> pool = new ArrayList<>();
			ArrayList<Float> weights = new ArrayList<>();
			for (Map.Entry<Class<? extends Curio>, Float> e : tiers[t].entrySet()){
				if (!isHeld(e.getKey()) && !excluded.contains(e.getKey())){
					pool.add(e.getKey());
					weights.add(e.getValue());
				}
			}
			if (!pool.isEmpty()){
				float[] probArray = new float[weights.size()];
				for (int i = 0; i < weights.size(); i++) probArray[i] = weights.get(i);
				return pool.get(Random.chances(probArray));
			}
			//0 阶来源只从 0 阶池取，不向低阶（不存在）也不向高阶补充
			if (tier == 0) break;
		}
		return null;
	}

	//固定阶数来源（BOSS/任务）：返回 n 个候选；全部池耗尽时返回空列表（调用方视为无奖励）
	public static ArrayList<Curio> rollCandidates(int n, int tier){
		ArrayList<Class<? extends Curio>> chosen = new ArrayList<>();
		ArrayList<Curio> result = new ArrayList<>();
		for (int i = 0; i < n; i++){
			Class<? extends Curio> c = rollTier(tier, chosen);
			if (c == null) break;
			chosen.add(c);
			result.add(Reflection.newInstance(c));
		}
		return result;
	}

	//权重阶数来源（兑换券）：每个候选独立按权重 roll 阶数，再从对应阶数池 roll 奇物
	public static ArrayList<Curio> rollCandidates(int n, float[] tierWeights){
		ArrayList<Class<? extends Curio>> chosen = new ArrayList<>();
		ArrayList<Curio> result = new ArrayList<>();
		for (int i = 0; i < n; i++){
			//排除已持有后各阶数池可能为空，需重算实际可用的阶数权重
			float[] available = new float[tierWeights.length];
			for (int t = 0; t < tierWeights.length; t++){
				boolean hasAvailable = false;
				for (Class<? extends Curio> c : tiers[t].keySet()){
					if (!isHeld(c) && !chosen.contains(c)){
						hasAvailable = true;
						break;
					}
				}
				available[t] = hasAvailable ? tierWeights[t] : 0;
			}
			float total = 0;
			for (float w : available) total += w;
			if (total <= 0) break;

			int tier = Random.chances(available);
			Class<? extends Curio> c = rollTier(tier, chosen);
			if (c == null) break;
			chosen.add(c);
			result.add(Reflection.newInstance(c));
		}
		return result;
	}
}
