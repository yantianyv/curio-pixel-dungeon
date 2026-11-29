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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.curios.Curio;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseCurio;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;
import java.util.Collection;

//待选择的奇物候选。以 Buff 形式挂在英雄身上：自动随英雄存档持久化、读档后自动恢复。
//防作弊依赖这一机制：候选项生成时即入档，选择窗口被强退打断后由 act() 重新弹出。
public class PendingCurioChoice extends Buff {

	private static final String OPTIONS = "options";

	private ArrayList<Curio> options = new ArrayList<>();

	public void setup(ArrayList<Curio> options){
		this.options = options;
	}

	@Override
	public boolean act() {
		//act 只在英雄回合后执行（窗口打开时回合不会推进），所以这里不会刷屏；
		//窗口一旦因任何原因消失（Home 键往返、场景重建等），下个回合即重新弹出
		if (!options.isEmpty() && target == Dungeon.hero && WndChooseCurio.active == null){
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					GameScene.show(new WndChooseCurio(options, PendingCurioChoice.this));
				}
			});
		}
		spend(TICK);
		return true;
	}

	public void choose(Curio chosen){
		options.clear();
		detach();
		if (!chosen.collect()){
			Buff.append(target, PendingCurio.class).set(chosen);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(OPTIONS, options);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		options = new ArrayList<>((Collection<Curio>)(Collection<?>) bundle.getCollection(OPTIONS));
	}
}
