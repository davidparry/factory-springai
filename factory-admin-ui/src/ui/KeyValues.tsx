import type { ReactNode } from "react";
import type { Help } from "../explain";
import { Tip } from "../help";

export type Pair = { label: ReactNode; value: ReactNode; help?: Help };

/** Facts as label and value. An explained label is the button that opens its explanation, so rows keep plain names. */
export function KeyValues({ pairs }: { pairs: Pair[] }) {
  return (
    <table className="pairs">
      <tbody>
        {pairs.map((pair, index) => (
          <tr key={index}>
            <th scope="row">{pair.help === undefined ? pair.label : <Tip value help={pair.help}>{pair.label}</Tip>}</th>
            <td>{pair.value}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
