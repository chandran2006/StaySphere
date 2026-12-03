import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip as ReTooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { Box, Typography } from '@mui/material'
import { CHART_COLORS, humanize, statusColor } from '../../constants'
import { formatCurrency, formatNumber } from '../../utils/format'

const axisProps = {
  tick: { fontSize: 11, fill: '#667085' },
  axisLine: { stroke: '#E4E7EC' },
  tickLine: false,
}

const tooltipStyle = {
  borderRadius: 10,
  border: '1px solid #E4E7EC',
  fontSize: 12,
  boxShadow: '0 8px 24px rgba(16,24,40,0.12)',
}

const EmptyChart = ({ message = 'No data for this period' }) => (
  <Box sx={{ height: '100%', display: 'grid', placeItems: 'center' }}>
    <Typography variant="body2" color="text.secondary">
      {message}
    </Typography>
  </Box>
)

const hasValues = (data) => Array.isArray(data) && data.some((point) => Number(point.value) > 0)

export function RevenueTrendChart({ data }) {
  if (!hasValues(data)) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <AreaChart data={data} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
        <defs>
          <linearGradient id="revenueFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="5%" stopColor="#0B1F3A" stopOpacity={0.25} />
            <stop offset="95%" stopColor="#0B1F3A" stopOpacity={0.02} />
          </linearGradient>
        </defs>
        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#EEF1F5" />
        <XAxis dataKey="label" {...axisProps} />
        <YAxis {...axisProps} width={62} tickFormatter={(value) => `₹${Math.round(value / 1000)}k`} />
        <ReTooltip
          contentStyle={tooltipStyle}
          formatter={(value) => [formatCurrency(value), 'Collected']}
        />
        <Area type="monotone" dataKey="value" stroke="#0B1F3A" strokeWidth={2.4} fill="url(#revenueFill)" />
      </AreaChart>
    </ResponsiveContainer>
  )
}

export function OccupancyBarChart({ data, vertical = false }) {
  if (!hasValues(data)) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} layout={vertical ? 'vertical' : 'horizontal'} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" vertical={vertical} horizontal={!vertical} stroke="#EEF1F5" />
        {vertical ? (
          <>
            <XAxis type="number" {...axisProps} domain={[0, 100]} tickFormatter={(value) => `${value}%`} />
            <YAxis type="category" dataKey="label" {...axisProps} width={90} />
          </>
        ) : (
          <>
            <XAxis dataKey="label" {...axisProps} />
            <YAxis {...axisProps} domain={[0, 100]} width={44} tickFormatter={(value) => `${value}%`} />
          </>
        )}
        <ReTooltip contentStyle={tooltipStyle} formatter={(value) => [`${value}%`, 'Occupancy']} />
        <Bar dataKey="value" fill="#C9A227" radius={[6, 6, 0, 0]} maxBarSize={46} />
      </BarChart>
    </ResponsiveContainer>
  )
}

export function BookingTrendChart({ data }) {
  if (!Array.isArray(data) || data.length === 0) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#EEF1F5" />
        <XAxis dataKey="label" {...axisProps} />
        <YAxis {...axisProps} width={40} allowDecimals={false} />
        <ReTooltip contentStyle={tooltipStyle} formatter={(value) => [formatNumber(value), 'Bookings']} />
        <Line
          type="monotone"
          dataKey="value"
          stroke="#2E7D6B"
          strokeWidth={2.4}
          dot={{ r: 3, fill: '#2E7D6B' }}
          activeDot={{ r: 5 }}
        />
      </LineChart>
    </ResponsiveContainer>
  )
}

export function RoomTypeRevenueChart({ data }) {
  if (!hasValues(data)) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <PieChart>
        <Pie
          data={data}
          dataKey="value"
          nameKey="label"
          innerRadius="52%"
          outerRadius="78%"
          paddingAngle={2}
          stroke="#fff"
        >
          {data.map((entry, index) => (
            <Cell key={entry.label} fill={CHART_COLORS[index % CHART_COLORS.length]} />
          ))}
        </Pie>
        <ReTooltip contentStyle={tooltipStyle} formatter={(value) => formatCurrency(value)} />
        <Legend
          verticalAlign="bottom"
          iconType="circle"
          formatter={(value) => <span style={{ fontSize: 12, color: '#475467' }}>{value}</span>}
        />
      </PieChart>
    </ResponsiveContainer>
  )
}

export function BookingStatusChart({ data }) {
  if (!hasValues(data)) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <PieChart>
        <Pie data={data} dataKey="value" nameKey="label" outerRadius="78%" stroke="#fff" paddingAngle={2}>
          {data.map((entry) => {
            const palette = statusColor(entry.label)
            return <Cell key={entry.label} fill={palette.fg} />
          })}
        </Pie>
        <ReTooltip
          contentStyle={tooltipStyle}
          formatter={(value, name) => [formatNumber(value), humanize(name)]}
        />
        <Legend
          verticalAlign="bottom"
          iconType="circle"
          formatter={(value) => <span style={{ fontSize: 12, color: '#475467' }}>{humanize(value)}</span>}
        />
      </PieChart>
    </ResponsiveContainer>
  )
}

export function RevenueByMethodChart({ data }) {
  if (!hasValues(data)) return <EmptyChart />
  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#EEF1F5" />
        <XAxis dataKey="label" {...axisProps} tickFormatter={humanize} />
        <YAxis {...axisProps} width={62} tickFormatter={(value) => `₹${Math.round(value / 1000)}k`} />
        <ReTooltip contentStyle={tooltipStyle} formatter={(value) => [formatCurrency(value), 'Collected']} />
        <Bar dataKey="value" fill="#5B7DB1" radius={[6, 6, 0, 0]} maxBarSize={46} />
      </BarChart>
    </ResponsiveContainer>
  )
}
