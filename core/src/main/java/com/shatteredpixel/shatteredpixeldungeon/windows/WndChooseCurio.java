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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PendingCurioChoice;
import com.shatteredpixel.shatteredpixeldungeon.items.curios.Curio;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

//奇物 N 选 1 窗口：强制选择，无法通过返回键关闭。
//防作弊不依赖本窗口：候选由 PendingCurioChoice buff 持久化，窗口只是其展示层。
public class WndChooseCurio extends Window {

	//当前打开的实例；窗口因任何原因消失（含 Android 后台切换导致的场景重建）都会清零，
	//供 PendingCurioChoice.act() 判定是否需要重新弹窗
	public static WndChooseCurio active = null;

	private static final int WIDTH = 150;
	private static final int GAP = 4;

	public WndChooseCurio(ArrayList<Curio> options, PendingCurioChoice source){
		super();
		active = this;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2f, GAP);
		add(title);

		RenderedTextBlock message = PixelScene.renderTextBlock(6);
		message.text(Messages.get(this, "message"), WIDTH);
		message.setPos(0, title.bottom() + GAP);
		add(message);

		float pos = message.bottom() + GAP;

		for (Curio curio : options){
			CurioButton btn = new CurioButton(curio){
				@Override
				protected void onClick() {
					GameScene.show(new WndCurioConfirm(curio, source, WndChooseCurio.this));
				}
			};
			btn.setRect(0, pos, WIDTH, 40);
			add(btn);
			pos = btn.bottom() + GAP;
		}

		resize(WIDTH, (int)pos);
	}

	//必须选择，无法放弃
	@Override
	public void onBackPressed() {
		//什么都不做
	}

	@Override
	public void hide() {
		super.hide();
		if (active == this) active = null;
	}

	@Override
	public void destroy() {
		super.destroy();
		if (active == this) active = null;
	}

	//选项条目：左侧 32px 原生图标，右侧奇物名（按阶数着色）+ 阶数标签
	private static class CurioButton extends Button {

		private final NinePatch bg;
		private final ItemSprite icon;
		private final RenderedTextBlock name;
		private final RenderedTextBlock tier;

		CurioButton(Curio curio){
			super();

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			addToBack(bg);

			icon = new ItemSprite();
			icon.view(curio);
			icon.scale.set(1f); //奇物专属界面按原生 32px 显示
			add(icon);

			name = PixelScene.renderTextBlock(curio.name(), 7);
			name.hardlight(tierColor(curio.tier));
			add(name);

			tier = PixelScene.renderTextBlock(curio.tierName(), 6);
			tier.hardlight(0xAAAAAA);
			add(tier);
		}

		private static int tierColor(int tier){
			switch (tier){
				case 0:  return 0xFF6666;
				case 2:  return 0x66CCFF;
				case 3:  return 0xFFCC33;
				default: return 0xFFFFFF;
			}
		}

		@Override
		protected void layout() {
			super.layout();
			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			icon.x = x + 4;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align(icon);

			float textX = icon.x + icon.width() + 6;
			float nameY = y + (height - name.height() - tier.height() - 2) / 2f;
			name.setPos(textX, nameY);
			tier.setPos(textX, name.bottom() + 2);
			PixelScene.align(name);
			PixelScene.align(tier);
		}

		@Override
		protected void onPointerDown() {
			bg.brightness(1.2f);
			Sample.INSTANCE.play(Assets.Sounds.CLICK);
		}

		@Override
		protected void onPointerUp() {
			bg.resetColor();
		}
	}

	private static class WndCurioConfirm extends WndOptions {

		public WndCurioConfirm(Curio curio, PendingCurioChoice source, Window parent){
			super(curioIcon(curio),
					curio.name(),
					curio.info(),
					Messages.get(WndChooseCurio.class, "choose"),
					Messages.get(WndChooseCurio.class, "cancel"));
			this.curio = curio;
			this.source = source;
			this.parentWnd = parent;
		}

		private final Curio curio;
		private final PendingCurioChoice source;
		private final Window parentWnd;

		private static ItemSprite curioIcon(Curio curio){
			ItemSprite icon = new ItemSprite();
			icon.view(curio);
			icon.scale.set(1f);
			return icon;
		}

		@Override
		protected void onSelect(int index) {
			if (index == 0){
				parentWnd.hide();
				source.choose(curio);
			}
		}

		//确认窗口允许返回（回到选择列表），只有外层选择窗口不可关闭
	}

}
