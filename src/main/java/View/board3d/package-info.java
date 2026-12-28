/**
 * The engine of the 3D table (bonus), written in plain Java with no extra libraries.
 * <p>
 * <b>How it works.</b> Every object is a signed distance field ({@link View.board3d.Shader.Sdf}):
 * a function that says how far a point is from the object's surface. Rays from the eye step
 * forward by that distance until they touch a surface ("ray marching"); {@link View.board3d.Shader}
 * then lights the point with a warm lamp (soft shadows), a cool window, the room's light,
 * ambient occlusion and reflections, and turns the light into screen colours (ACES curve).
 * <p>
 * Ray marching every pixel is too slow for an animated game, so the work is split:
 * <ul>
 *   <li>{@link View.board3d.Bake} lights the still parts once - the board seen from above and the
 *       table top - and keeps them as pictures. The board's light is kept apart from its colours,
 *       so the theme's picture of the board (with the squares of this game) is laid on it in a
 *       moment.</li>
 *   <li>{@link View.board3d.Warp} lays those pictures on the screen as seen by the
 *       {@link View.board3d.Camera3D}, many times a second, from any side.</li>
 *   <li>{@link View.board3d.Sprite} draws each piece once per colour and viewing angle, and a die
 *       every frame while it rolls; {@link View.board3d.DieThrow} works out how a thrown die
 *       flies, bounces and stops on the rolled number.</li>
 * </ul>
 * {@link View.Board3DView} puts it together in the game.
 */
package View.board3d;
