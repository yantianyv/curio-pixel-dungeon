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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public abstract class Curio extends Item {

	//0阶为负面奇物
	public int tier = 1;

	//可损毁性为类级特性，由子类按需覆写
	public boolean destructible(){
		return false;
	}

	//损毁只是状态变化，奇物仍保留在物品栏中，可被修复
	public boolean destroyed = false;

	{
		//unique 使奇物不会被偷窃（Thief.steal 跳过 unique 物品）
		unique = true;
		levelKnown = true;
		cursedKnown = true;
	}

	//奇物不可丢弃、不可投掷
	@Override
	public ArrayList<String> actions(Hero hero) {
		return new ArrayList<>();
	}

	//价值为 0 使奇物不可出售（Shopkeeper 过滤 value() <= 0 的物品）
	@Override
	public int value() {
		return 0;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	public boolean isActive(){
		return !destroyed;
	}

	//region 生命周期钩子，子类按需重写
	public void onGet(Hero hero) {}
	public void onDestroy(Hero hero) {}
	public void onRepair(Hero hero) {}
	public void onRemove(Hero hero) {}
	//endregion

	//onGet 只应在真正获得时触发一次。
	//collect 存在两条会误触发的路径：拾取时向嵌套容器的递归 collect（同一物品调用多次），
	//以及存档恢复时 Bag.restoreFromBundle 会重新 collect 所有物品。
	private boolean collecting = false;

	@Override
	public boolean collect(Bag container) {
		if (collecting) {
			return super.collect(container);
		}
		collecting = true;
		boolean result = super.collect(container);
		collecting = false;
		if (result
				&& !Belongings.bundleRestoring
				&& Dungeon.hero != null
				&& Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.getItem(getClass()) == this) {
			onGet(Dungeon.hero);
		}
		return result;
	}

	public final boolean destroy(){
		if (!destructible() || destroyed) return false;
		destroyed = true;
		if (Dungeon.hero != null) onDestroy(Dungeon.hero);
		updateQuickslot();
		return true;
	}

	public final boolean repair(){
		if (!destroyed) return false;
		destroyed = false;
		if (Dungeon.hero != null) onRepair(Dungeon.hero);
		updateQuickslot();
		return true;
	}

	//移除是真正的失去奇物（目前仅生命之泉移除负面奇物一条路径），与损毁无关
	public final boolean removeFromInventory(){
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return false;
		Bag container = findContainer(Dungeon.hero.belongings.backpack, this);
		if (container == null) return false;
		detach(container);
		onRemove(Dungeon.hero);
		return true;
	}

	private static Bag findContainer(Bag bag, Item item){
		if (bag.items.contains(item)) return bag;
		for (Item i : bag.items){
			if (i instanceof Bag){
				Bag result = findContainer((Bag) i, item);
				if (result != null) return result;
			}
		}
		return null;
	}

	//查询式生效：效果判定点调用，belongings 迭代会递归搜索容器内的物品
	public static <T extends Curio> T held(Class<T> type){
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return null;
		return Dungeon.hero.belongings.getItem(type);
	}

	public String tierName(){
		return Messages.get(Curio.class, tier == 0 ? "tier_negative" : "tier_" + tier);
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(Curio.class, "tier_line", tierName());
		if (destroyed){
			info += "\n" + Messages.get(Curio.class, "destroyed_line");
		}
		return info;
	}

	private static final String DESTROYED = "destroyed";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DESTROYED, destroyed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		destroyed = bundle.getBoolean(DESTROYED);
	}
}
