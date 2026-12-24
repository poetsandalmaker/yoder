import { WidgetGrid } from '../components/WidgetGrid';
import { layouts, type LayoutId } from '../widgets/layouts';

type Props = {
  layout: LayoutId;
  onExpandMap: () => void;
};

export function HomeView({ layout, onExpandMap }: Props) {
  return <WidgetGrid slots={layouts[layout].slots} onExpandMap={onExpandMap} />;
}
