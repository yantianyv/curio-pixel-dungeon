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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

public class CurioHolder extends Bag {

	{
		//暂用官方绒布袋图标，后续换成 curios.png 中的专属图标
		image = ItemSpriteSheet.POUCH;

		//unique 使其不可被偷窃
		unique = true;
	}

	//固定容量，数值待平衡（文档第八章待决策项）；满后拾取的奇物溢出到主背包
	@Override
	public int capacity() {
		return 12;
	}

	@Override
	public boolean canHold( Item item ) {
		if (item instanceof Curio){
			return super.canHold(item);
		} else {
			return false;
		}
	}

	//不可丢弃、不可投掷；点击打开由背包 UI 对 Bag 的默认处理提供
	@Override
	public ArrayList<String> actions(Hero hero) {
		return new ArrayList<>();
	}

	//价值为 0 使其不可出售
	@Override
	public int value() {
		return 0;
	}
}
